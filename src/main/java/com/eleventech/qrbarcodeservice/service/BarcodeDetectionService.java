package com.eleventech.qrbarcodeservice.service;

import com.eleventech.qrbarcodeservice.model.BarcodeDecodeResponse;
import com.eleventech.qrbarcodeservice.model.DecodedCode;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.ResultPoint;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.multi.GenericMultipleBarcodeReader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.awt.image.ColorModel;
import javax.imageio.ImageIO;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BarcodeDetectionService {

    private static final int[] ROTATIONS = {0, 90, 180, 270};
    private static final int PDF_RENDER_DPI = 300;

    public BarcodeDecodeResponse decode(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty or missing.");
        }

        String filename = file.getOriginalFilename();
        List<DecodedCode> allCodes = new ArrayList<>();

        if (isPdf(filename, file)) {
            try (PDDocument document = PDDocument.load(file.getInputStream())) {
                PDFRenderer renderer = new PDFRenderer(document);
                int pageCount = document.getNumberOfPages();
                for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                    BufferedImage pageImage = renderer.renderImageWithDPI(pageIndex, PDF_RENDER_DPI);
                    allCodes.addAll(decodeImage(pageImage, pageIndex + 1));
                }
            }
        } else {
            BufferedImage image = ImageIO.read(file.getInputStream());
            if (image == null) {
                throw new IOException("Unsupported or unreadable image file: " + filename);
            }
            allCodes.addAll(decodeImage(image, 1));
        }

        BarcodeDecodeResponse response = new BarcodeDecodeResponse();
        response.setFileName(filename);
        response.setCodes(allCodes);
        response.setTotalCodesFound(allCodes.size());
        return response;
    }
    private BufferedImage invert(BufferedImage image) {
        BufferedImage inverted = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int rgba = image.getRGB(x, y);
                int alpha = (rgba >> 24) & 0xff;
                int red = 255 - ((rgba >> 16) & 0xff);
                int green = 255 - ((rgba >> 8) & 0xff);
                int blue = 255 - (rgba & 0xff);
                int invertedRgba = (alpha << 24) | (red << 16) | (green << 8) | blue;
                inverted.setRGB(x, y, invertedRgba);
            }
        }
        return inverted;
    }

    private boolean isPdf(String filename, MultipartFile file) {
        if (filename != null && filename.toLowerCase().endsWith(".pdf")) {
            return true;
        }
        String contentType = file.getContentType();
        return contentType != null && contentType.equalsIgnoreCase("application/pdf");
    }

    private List<DecodedCode> decodeImage(BufferedImage originalImage, int pageNumber) {
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, Arrays.asList(BarcodeFormat.values()));

        Map<String, DecodedCode> found = new LinkedHashMap<>();

        for (int rotation : ROTATIONS) {
            BufferedImage rotated = rotate(originalImage, rotation);

            // Normal pass
            List<Result> results = decodeMultipleFromImage(rotated, hints);
            for (Result result : results) {
                String key = result.getBarcodeFormat() + "|" + result.getText();
                found.putIfAbsent(key, toDecodedCode(result, pageNumber, rotation));
            }

            // Only try the inverted pass if the normal pass found nothing at this rotation —
            // saves work, since most documents are normal (dark-on-light) polarity
            if (results.isEmpty()) {
                BufferedImage invertedImage = invert(rotated);
                List<Result> invertedResults = decodeMultipleFromImage(invertedImage, hints);
                for (Result result : invertedResults) {
                    String key = result.getBarcodeFormat() + "|" + result.getText();
                    found.putIfAbsent(key, toDecodedCode(result, pageNumber, rotation));
                }
            }
        }

        return new ArrayList<>(found.values());
    }

    private List<Result> decodeMultipleFromImage(BufferedImage image, Map<DecodeHintType, Object> hints) {
        LuminanceSource source = new BufferedImageLuminanceSource(image);
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));

        try {
            GenericMultipleBarcodeReader multiReader =
                    new GenericMultipleBarcodeReader(new MultiFormatReader());
            Result[] results = multiReader.decodeMultiple(bitmap, hints);
            return results != null ? Arrays.asList(results) : List.of();
        } catch (NotFoundException e) {
            return List.of();
        }
    }

    private DecodedCode toDecodedCode(Result result, int pageNumber, int rotationApplied) {
        DecodedCode code = new DecodedCode();
        code.setType(result.getBarcodeFormat().name());
        code.setContent(result.getText());
        code.setPageNumber(pageNumber);
        code.setRotationApplied(rotationApplied);

        ResultPoint[] points = result.getResultPoints();
        if (points != null && points.length > 0) {
            double[] box = new double[points.length * 2];
            for (int i = 0; i < points.length; i++) {
                if (points[i] != null) {
                    box[i * 2] = points[i].getX();
                    box[i * 2 + 1] = points[i].getY();
                }
            }
            code.setBoundingBox(box);
        }
        return code;
    }

    private BufferedImage rotate(BufferedImage image, int degrees) {
        if (degrees == 0) {
            return image;
        }

        double radians = Math.toRadians(degrees);
        double sin = Math.abs(Math.sin(radians));
        double cos = Math.abs(Math.cos(radians));
        int w = image.getWidth();
        int h = image.getHeight();
        int newWidth = (int) Math.floor(w * cos + h * sin);
        int newHeight = (int) Math.floor(h * cos + w * sin);

        BufferedImage rotated = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_ARGB);

        AffineTransform transform = new AffineTransform();
        transform.translate(newWidth / 2.0, newHeight / 2.0);
        transform.rotate(radians);
        transform.translate(-w / 2.0, -h / 2.0);

        AffineTransformOp op = new AffineTransformOp(transform, AffineTransformOp.TYPE_BILINEAR);
        op.filter(image, rotated);
        return rotated;
    }
}
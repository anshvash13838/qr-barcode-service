package com.eleventech.qrbarcodeservice.controller;

import com.eleventech.qrbarcodeservice.model.BarcodeDecodeResponse;
import com.eleventech.qrbarcodeservice.service.BarcodeDetectionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/barcode")
public class BarcodeDecodeController {

    private final BarcodeDetectionService barcodeDetectionService;

    public BarcodeDecodeController(BarcodeDetectionService barcodeDetectionService) {
        this.barcodeDetectionService = barcodeDetectionService;
    }

    @PostMapping(value = "/decode", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> decode(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "No file uploaded."));
        }

        try {
            BarcodeDecodeResponse response = barcodeDetectionService.decode(file);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(Map.of("error", "Failed to process file: " + e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Unexpected error while decoding: " + e.getMessage()));
        }
    }
}
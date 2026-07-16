# QR & Barcode Detection Service

A Spring Boot module that detects and decodes QR codes and barcodes from scanned images or PDF documents, and returns the results in structured JSON. Built as part of the document intelligence OCR project at Eleven Tech Studio.

## What it does

- Detects **QR codes and linear barcodes** (Code 39, Code 128, EAN-13, UPC-A, and other ZXing-supported formats)
- Supports **multiple codes in a single image**, even mixed formats
- Handles **image files** (PNG, JPEG, BMP, WebP) and **multi-page PDFs**
- Tries **multiple rotations** (0°/90°/180°/270°) so codes aren't missed due to orientation
- Falls back to an **inverted-color pass** for dark-mode / inverted screenshots (e.g. QR codes from apps in dark theme)
- Fails gracefully — returns an empty result set instead of erroring out when nothing is found

## Tech stack

- **Spring Boot** — REST API
- **ZXing** (`core` + `javase`) — QR/barcode decoding
- **Apache PDFBox** — renders PDF pages to images for scanning
- **TwelveMonkeys ImageIO** (`imageio-webp` + `imageio-core`) — adds WebP image support, which Java doesn't handle natively

## Running it

```bash
./mvnw spring-boot:run
```

The app starts on port `8080` by default.

## API

### `POST /api/barcode/decode`

Upload a single image or PDF file for decoding.

**Request:**
```bash
curl -X POST http://localhost:8080/api/barcode/decode \
     -F "file=@/path/to/document.pdf"
```

**Response:**
```json
{
  "fileName": "document.pdf",
  "totalCodesFound": 2,
  "codes": [
    {
      "type": "QR_CODE",
      "content": "upi://pay?pa=example@bank&pn=Name",
      "pageNumber": 1,
      "rotationApplied": 0,
      "boundingBox": [120.0, 340.0, 120.0, 460.0, 240.0, 460.0, 240.0, 340.0]
    },
    {
      "type": "CODE_128",
      "content": "ABC-1234",
      "pageNumber": 2,
      "rotationApplied": 0,
      "boundingBox": [50.5, 88.2, 210.5, 88.2]
    }
  ]
}
```

**Response fields:**
| Field | Description |
|---|---|
| `type` | Barcode format, e.g. `QR_CODE`, `CODE_128`, `CODE_39`, `EAN_13`, `UPC_A` |
| `content` | Decoded text/data from the code |
| `pageNumber` | 1-indexed page number (always `1` for plain images) |
| `rotationApplied` | Rotation (in degrees) at which the code was found |
| `boundingBox` | Flattened corner coordinates `[x1, y1, x2, y2, ...]` of the code in the image |

If no codes are found, `codes` will be an empty array and `totalCodesFound` will be `0` — this is expected behavior for undecodable input (e.g. severely blurred images), not an error.

## Known limitations

- Severely blurred or extremely low-resolution codes (where individual modules blur together) cannot be decoded — this is a fundamental limit of barcode/QR reading, not specific to this implementation.
- Very large multi-page PDFs are processed sequentially page-by-page; for large batches, consider parallelizing (e.g. `CompletableFuture` per page).

## Project structure

```
src/main/java/com/eleventech/qrbarcodeservice/
├── controller/
│   └── BarcodeDecodeController.java   # REST endpoint
├── service/
│   └── BarcodeDetectionService.java   # Core detection/decoding logic
└── model/
    ├── DecodedCode.java               # Single decoded result
    └── BarcodeDecodeResponse.java     # API response wrapper
```
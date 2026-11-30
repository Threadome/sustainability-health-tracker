package com.threadome.tracker.ocr;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * THREAD-23: accepts a photo of a care tag. THREAD-24: turns the text read from it into materials.
 *
 * <p>POST /api/ocr/upload (multipart form, field "file") checks that the photo is a real JPG or PNG
 * under 10 MB and answers with what it received. Nothing is stored. OCR itself runs in the browser
 * with Tesseract.js (see docs/ocr-decision.md), so this endpoint is the server-side check, and the
 * place to plug in server-side OCR later if we ever need Plan B.
 */
@RestController
@RequestMapping("/api/ocr")
public class OcrController {

    private final TagPhotoValidator validator;
    private final TagTextParser parser;

    public OcrController(TagPhotoValidator validator, TagTextParser parser) {
        this.validator = validator;
        this.parser = parser;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TagPhotoResponse upload(@RequestParam("file") MultipartFile file) {
        String contentType = validator.check(file);
        return new TagPhotoResponse(file.getOriginalFilename(), contentType, file.getSize(), "Photo received");
    }

    /**
     * THREAD-24: POST /api/ocr/parse with {"text": "..."} (what Tesseract.js read in the browser).
     * Always answers 200 with whatever it could find; unreadable text gives no items and a warning.
     */
    @PostMapping("/parse")
    public ParseTextResponse parse(@RequestBody(required = false) ParseTextRequest request) {
        return parser.parse(request == null ? null : request.text());
    }
}
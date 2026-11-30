package com.threadome.tracker.ocr;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * THREAD-23: accepts a photo of a care tag.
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

    public OcrController(TagPhotoValidator validator) {
        this.validator = validator;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TagPhotoResponse upload(@RequestParam("file") MultipartFile file) {
        String contentType = validator.check(file);
        return new TagPhotoResponse(file.getOriginalFilename(), contentType, file.getSize(), "Photo received");
    }
}
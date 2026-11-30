package com.threadome.tracker.ocr;

/** What POST /api/ocr/upload received. contentType is what the file really is, worked out from its bytes. */
public record TagPhotoResponse(String fileName, String contentType, long sizeBytes, String message) {
}
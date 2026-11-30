package com.threadome.tracker.ocr;

/** THREAD-24: body of POST /api/ocr/parse, the raw text Tesseract.js read from the photo. */
public record ParseTextRequest(String text) {
}
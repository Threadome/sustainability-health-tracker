package com.threadome.tracker.ocr;

/** The upload isn't a usable JPG or PNG. Mapped to HTTP 400 with the friendly message. */
public class InvalidTagPhotoException extends RuntimeException {

    public InvalidTagPhotoException(String detail) {
        super(detail);
    }
}
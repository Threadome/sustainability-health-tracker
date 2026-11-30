package com.threadome.tracker.ocr;

/** The upload is over 10 MB. Mapped to HTTP 413 with the friendly message. */
public class TagPhotoTooLargeException extends RuntimeException {

    public TagPhotoTooLargeException() {
        super("The photo is bigger than 10 MB.");
    }
}
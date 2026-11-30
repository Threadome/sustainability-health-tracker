package com.threadome.tracker.ocr;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * THREAD-23: checks an uploaded tag photo. Only JPG and PNG, at most 10 MB.
 *
 * <p>The type is worked out from the first bytes of the file (its "magic number"), not from the
 * name or the type the browser claims, so a renamed PDF or text file is still rejected.
 */
@Component
public class TagPhotoValidator {

    /** 10 MB. Keep in sync with spring.servlet.multipart.max-file-size and the frontend check. */
    public static final long MAX_BYTES = 10L * 1024 * 1024;

    /** Shown to the user for every rejected photo; the details say exactly what was wrong. */
    public static final String FRIENDLY_MESSAGE = "Please upload a JPG or PNG photo under 10 MB";

    private static final byte[] JPEG_START = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_START = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    /** Returns "image/jpeg" or "image/png", or throws InvalidTagPhotoException / TagPhotoTooLargeException. */
    public String check(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidTagPhotoException("The file is empty.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new TagPhotoTooLargeException();
        }
        byte[] start = readStart(file);
        if (startsWith(start, JPEG_START)) {
            return "image/jpeg";
        }
        if (startsWith(start, PNG_START)) {
            return "image/png";
        }
        throw new InvalidTagPhotoException("That file isn't a JPG or PNG image.");
    }

    private static byte[] readStart(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(PNG_START.length);
        } catch (IOException e) {
            throw new InvalidTagPhotoException("The file could not be read.");
        }
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        return data.length >= prefix.length && Arrays.equals(data, 0, prefix.length, prefix, 0, prefix.length);
    }
}
package com.threadome.tracker.common;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.threadome.tracker.auth.EmailAlreadyUsedException;
import com.threadome.tracker.auth.InvalidCredentialsException;
import com.threadome.tracker.auth.NotLoggedInException;
import com.threadome.tracker.ocr.InvalidTagPhotoException;
import com.threadome.tracker.ocr.TagPhotoTooLargeException;
import com.threadome.tracker.ocr.TagPhotoValidator;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleValidation(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();
        return new ApiError("Validation failed", details);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleIllegalArgument(IllegalArgumentException ex) {
        return ApiError.of(ex.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleNotFound(NotFoundException ex) {
        return ApiError.of(ex.getMessage());
    }

    // THREAD-23: tag photo upload (POST /api/ocr/upload)
    @ExceptionHandler(InvalidTagPhotoException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleInvalidTagPhoto(InvalidTagPhotoException ex) {
        return new ApiError(TagPhotoValidator.FRIENDLY_MESSAGE, List.of(ex.getMessage()));
    }

    @ExceptionHandler(TagPhotoTooLargeException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public ApiError handleTagPhotoTooLarge(TagPhotoTooLargeException ex) {
        return new ApiError(TagPhotoValidator.FRIENDLY_MESSAGE, List.of(ex.getMessage()));
    }

    // Spring itself rejects uploads over spring.servlet.multipart.max-file-size before our code runs
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public ApiError handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        return new ApiError(TagPhotoValidator.FRIENDLY_MESSAGE, List.of("The photo is bigger than 10 MB."));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleMissingPart(MissingServletRequestPartException ex) {
        return new ApiError("No file was sent", List.of("Send the photo in a form field called \"" + ex.getRequestPartName() + "\"."));
    }

    // THREAD-26: register and login
    @ExceptionHandler(EmailAlreadyUsedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleEmailAlreadyUsed(EmailAlreadyUsedException ex) {
        return ApiError.of(ex.getMessage());
    }

    @ExceptionHandler({InvalidCredentialsException.class, NotLoggedInException.class})
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ApiError handleUnauthorized(RuntimeException ex) {
        return ApiError.of(ex.getMessage());
    }
}
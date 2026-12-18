package com.campus.courseqa.common.exception;

import org.springframework.http.HttpStatus;

/** 413 — the uploaded file exceeds the configured size limit. */
public class PayloadTooLargeException extends ApiException {
    public PayloadTooLargeException(String message) {
        super(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", message);
    }
}

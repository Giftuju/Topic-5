package com.campus.courseqa.common.exception;

import org.springframework.http.HttpStatus;

/** 400 — the request is syntactically valid but violates a business rule (e.g. invalid file type). */
public class BadRequestException extends ApiException {
    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
    }

    public BadRequestException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }
}

package com.campus.courseqa.common.exception;

import org.springframework.http.HttpStatus;

/** 409 — the request conflicts with existing data (duplicate value, or deleting a record that is still in use). */
public class ConflictException extends ApiException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, "CONFLICT", message);
    }
}

package com.campus.courseqa.common.exception;

import org.springframework.http.HttpStatus;

/** 401 — authentication is missing, invalid or expired. */
public class UnauthorizedException extends ApiException {
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
    }
}

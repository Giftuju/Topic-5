package com.campus.courseqa.common.exception;

import org.springframework.http.HttpStatus;

/** 403 — the user is authenticated but is not allowed to perform this action or see this resource. */
public class ForbiddenException extends ApiException {
    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }
}

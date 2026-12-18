package com.campus.courseqa.document;

/**
 * Processing lifecycle of an uploaded document:
 * UPLOADED -> PROCESSING -> READY (searchable) or FAILED (see errorMessage).
 * A FAILED or READY document can be reprocessed, which restarts the cycle.
 */
public enum DocumentStatus {
    UPLOADED,
    PROCESSING,
    READY,
    FAILED
}

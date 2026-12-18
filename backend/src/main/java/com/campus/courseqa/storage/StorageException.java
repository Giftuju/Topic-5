package com.campus.courseqa.storage;

/** Internal failure while reading or writing a stored file (surfaces as HTTP 500). */
public class StorageException extends RuntimeException {
    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}

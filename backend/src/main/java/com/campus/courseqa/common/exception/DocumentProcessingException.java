package com.campus.courseqa.common.exception;

/**
 * Internal failure while extracting or chunking an uploaded document.
 * Its message is stored in course_documents.error_message and shown to the uploader;
 * it is never returned as an HTTP error because processing happens after the upload request.
 */
public class DocumentProcessingException extends RuntimeException {
    public DocumentProcessingException(String message) {
        super(message);
    }

    public DocumentProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}

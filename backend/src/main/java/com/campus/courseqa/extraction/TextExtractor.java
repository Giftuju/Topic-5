package com.campus.courseqa.extraction;

import java.nio.file.Path;

/**
 * Strategy interface: one implementation per supported document format.
 * Adding a new format means adding a new TextExtractor bean; no existing code changes.
 */
public interface TextExtractor {

    /** Lower-case file extension handled by this extractor, e.g. "pdf". */
    String supportedExtension();

    /**
     * Reads the file and returns its text as ordered blocks.
     *
     * @throws com.campus.courseqa.common.exception.DocumentProcessingException
     *         when the file is corrupted, encrypted, or contains no extractable text
     */
    ExtractionResult extract(Path file);
}

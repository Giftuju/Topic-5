package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Selects the right {@link TextExtractor} for a file extension. */
@Component
public class ExtractorRegistry {

    private final Map<String, TextExtractor> extractors;

    public ExtractorRegistry(List<TextExtractor> extractorList) {
        this.extractors = extractorList.stream()
                .collect(Collectors.toUnmodifiableMap(TextExtractor::supportedExtension, Function.identity()));
    }

    public TextExtractor forExtension(String extension) {
        TextExtractor extractor = extractors.get(extension == null ? "" : extension.toLowerCase(Locale.ROOT));
        if (extractor == null) {
            throw new DocumentProcessingException("Unsupported file format: ." + extension);
        }
        return extractor;
    }
}

package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Extracts paragraphs from a plain-text (.txt) file encoded in UTF-8. */
@Component
public class PlainTextExtractor implements TextExtractor {

    /** Paragraphs are separated by blank lines. */
    private static final Pattern BLANK_LINE_SEPARATOR = Pattern.compile("\\R\\s*\\R+");

    @Override
    public String supportedExtension() {
        return "txt";
    }

    @Override
    public ExtractionResult extract(Path file) {
        String text;
        try {
            text = TextNormalizer.decodeUtf8Strict(Files.readAllBytes(file));
        } catch (IOException ex) {
            throw new DocumentProcessingException("The text file could not be read", ex);
        }
        if (text.indexOf('\0') >= 0) {
            throw new DocumentProcessingException("The file appears to contain binary data, not plain text");
        }
        List<ExtractedBlock> blocks = new ArrayList<>();
        for (String paragraph : BLANK_LINE_SEPARATOR.split(text)) {
            String cleaned = TextNormalizer.normalize(paragraph);
            if (!cleaned.isEmpty()) {
                blocks.add(new ExtractedBlock(cleaned, null, null));
            }
        }
        return new ExtractionResult(blocks);
    }
}

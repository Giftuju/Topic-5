package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * Text normalisation utilities shared by extractors, the chunker and the validator.
 *
 * <p>Normalisation makes text from different formats comparable and searchable:
 * Unicode compatibility forms are unified (NFKC), typographic spaces become ordinary
 * spaces, control characters and zero-width characters are removed, and all runs of
 * whitespace collapse to a single space.</p>
 */
public final class TextNormalizer {

    private static final Pattern WHITESPACE_RUN =
            Pattern.compile("[\\s\\u00A0\\u1680\\u2000-\\u200B\\u202F\\u205F\\u3000]+");

    private TextNormalizer() {
    }

    /** Returns a clean, single-spaced version of the given text (never null). */
    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String text = Normalizer.normalize(raw, Normalizer.Form.NFKC);
        text = text.replace("\uFEFF", "");
        return WHITESPACE_RUN.matcher(text).replaceAll(" ").trim();
    }

    /**
     * Decodes bytes as strict UTF-8, rejecting malformed sequences instead of silently
     * replacing them with '?' characters. A leading byte-order mark is removed.
     */
    public static String decodeUtf8Strict(byte[] bytes) {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            String text = decoder.decode(ByteBuffer.wrap(bytes)).toString();
            return text.startsWith("\uFEFF") ? text.substring(1) : text;
        } catch (CharacterCodingException ex) {
            throw new DocumentProcessingException("The file is not valid UTF-8 text", ex);
        }
    }

    /** Counts whitespace-separated words. */
    public static int countWords(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return text.trim().split("\\s+").length;
    }

    /** Cuts text to at most maxLength characters (used for section titles). */
    public static String truncate(String text, int maxLength) {
        if (text == null) {
            return null;
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength).trim();
    }
}

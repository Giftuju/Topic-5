package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextNormalizerTest {

    @Test
    void normalizesWhitespaceAndUnicodeForms() {
        String raw = "  Database\u00A0\u00A0normalization\r\n\tremoves   redundancy\u200B  ";
        assertEquals("Database normalization removes redundancy", TextNormalizer.normalize(raw));
    }

    @Test
    void appliesUnicodeCompatibilityNormalization() {
        // Full-width Latin letters (NFKC) become ordinary ASCII letters.
        assertEquals("SQL", TextNormalizer.normalize("\uFF33\uFF31\uFF2C"));
    }

    @Test
    void removesByteOrderMark() {
        String text = TextNormalizer.decodeUtf8Strict("\uFEFFhello".getBytes(StandardCharsets.UTF_8));
        assertEquals("hello", text);
    }

    @Test
    void normalizeNeverReturnsNull() {
        assertEquals("", TextNormalizer.normalize(null));
    }

    @Test
    void strictUtf8DecodingRejectsInvalidBytes() {
        byte[] invalid = new byte[]{(byte) 0xC3, (byte) 0x28};
        assertThrows(DocumentProcessingException.class, () -> TextNormalizer.decodeUtf8Strict(invalid));
    }

    @Test
    void countsWordsAndTruncates() {
        assertEquals(0, TextNormalizer.countWords("   "));
        assertEquals(4, TextNormalizer.countWords("one two  three four"));
        assertEquals("abcde", TextNormalizer.truncate("abcdefgh", 5));
        assertTrue(TextNormalizer.truncate(null, 5) == null);
    }
}

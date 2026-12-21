package com.campus.courseqa.faq;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** Unit tests for the CR-5A FAQ duplicate-detection key. */
class FaqQuestionNormalizerTest {

    @Test
    void normalisesCasePunctuationAndRepeatedSpaces() {
        assertEquals("what is a composite key", FaqQuestionNormalizer.normalize("  What is a COMPOSITE   key? "));
        assertEquals(FaqQuestionNormalizer.normalize("What is database normalization?"),
                FaqQuestionNormalizer.normalize("what is database normalization"));
    }

    @Test
    void keepsDifferentQuestionsDifferent() {
        assertNotEquals(FaqQuestionNormalizer.normalize("What is a primary key?"),
                FaqQuestionNormalizer.normalize("What is a foreign key?"));
    }

    @Test
    void keepsUnicodeLettersAndDigits() {
        assertEquals("café 2nf", FaqQuestionNormalizer.normalize("Café 2NF !"));
    }

    @Test
    void nullAndBlankBecomeEmpty() {
        assertEquals("", FaqQuestionNormalizer.normalize(null));
        assertEquals("", FaqQuestionNormalizer.normalize("  ?! "));
    }
}

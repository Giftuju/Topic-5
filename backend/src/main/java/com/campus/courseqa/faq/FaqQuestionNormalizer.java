package com.campus.courseqa.faq;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Canonical form of an FAQ question, used for duplicate detection (CR-5A: "convert to FAQ"
 * and normal FAQ maintenance) and for the {@code faqExists} flag on Low-Satisfaction Questions.
 *
 * <p>Two questions are considered the same when they have the same Unicode letters/digits after
 * NFKC (Unicode Normalization Form KC) normalisation, lower-casing and replacing every run of
 * punctuation/whitespace with one space. Example: {@code "What is a composite key?"} and
 * {@code "  what is a COMPOSITE   key "} both become {@code "what is a composite key"}.</p>
 */
public final class FaqQuestionNormalizer {

    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^\\p{L}\\p{N}]+");

    private FaqQuestionNormalizer() {
    }

    public static String normalize(String question) {
        if (question == null) {
            return "";
        }
        String folded = Normalizer.normalize(question, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        return NON_ALPHANUMERIC.matcher(folded).replaceAll(" ").trim();
    }
}

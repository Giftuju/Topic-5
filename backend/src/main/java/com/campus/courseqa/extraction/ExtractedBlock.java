package com.campus.courseqa.extraction;

/**
 * One logical block of text (a paragraph, heading, list item or table row) produced by a
 * {@link TextExtractor}, together with the location information that could be identified reliably.
 *
 * @param text         raw block text (normalised later by TextNormalizer)
 * @param pageNumber   1-based PDF page number, or null when the format has no fixed pages
 * @param sectionTitle nearest heading / section title, or null when none can be identified
 */
public record ExtractedBlock(String text, Integer pageNumber, String sectionTitle) {
}

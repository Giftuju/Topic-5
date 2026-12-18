package com.campus.courseqa.knowledge;

/**
 * Character range [start, end) inside a passage that matched a query term.
 * The frontend wraps exactly these ranges in &lt;mark&gt; — the text itself is rendered as
 * plain text, never as HTML, so document content cannot inject scripts (XSS).
 */
public record HighlightRange(int start, int end, String term) {
}

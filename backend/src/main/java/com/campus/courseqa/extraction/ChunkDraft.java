package com.campus.courseqa.extraction;

/**
 * A searchable chunk produced by {@link DocumentChunker}, before it is saved to knowledge_chunks.
 *
 * @param chunkIndex   0-based position inside the document
 * @param content      normalised chunk text (about 200-250 words at most)
 * @param sectionTitle section heading shared by the chunk, or null
 * @param pageStart    first PDF page covered by the chunk (null for formats without pages)
 * @param pageEnd      last PDF page covered by the chunk (null for formats without pages)
 * @param charStart    start offset in the normalised document text
 * @param charEnd      end offset (exclusive) in the normalised document text
 * @param wordCount    number of whitespace-separated words in the content
 */
public record ChunkDraft(
        int chunkIndex,
        String content,
        String sectionTitle,
        Integer pageStart,
        Integer pageEnd,
        int charStart,
        int charEnd,
        int wordCount
) {
}

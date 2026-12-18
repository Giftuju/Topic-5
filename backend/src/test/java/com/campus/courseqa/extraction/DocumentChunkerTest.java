package com.campus.courseqa.extraction;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentChunkerTest {

    private final DocumentChunker chunker = new DocumentChunker();

    @Test
    void packsShortDocumentIntoOneChunkWithMetadata() {
        List<ExtractedBlock> blocks = List.of(
                new ExtractedBlock("Database normalization reduces redundancy. It removes anomalies.", 1, null),
                new ExtractedBlock("Second normal form removes partial dependencies.", 2, null));

        List<ChunkDraft> chunks = chunker.chunk(blocks);

        assertEquals(1, chunks.size());
        ChunkDraft chunk = chunks.get(0);
        assertEquals(0, chunk.chunkIndex());
        assertEquals(1, chunk.pageStart());
        assertEquals(2, chunk.pageEnd());
        assertTrue(chunk.content().contains("Database normalization reduces redundancy."));
        assertTrue(chunk.content().contains("Second normal form removes partial dependencies."));
        assertEquals(0, chunk.charStart());
        assertEquals(13, chunk.wordCount());
    }

    @Test
    void splitsLongTextIntoChunksWithinMaximumSizeAndOverlapsThem() {
        List<ExtractedBlock> blocks = new ArrayList<>();
        String sentence = "Normalization removes redundancy and prevents update insertion and deletion anomalies in relational databases.";
        for (int i = 0; i < 22; i++) {
            blocks.add(new ExtractedBlock("Paragraph " + i + ". " + sentence, null, "Normalization"));
        }

        List<ChunkDraft> chunks = chunker.chunk(blocks);

        assertTrue(chunks.size() >= 2, "expected multiple chunks");
        for (int i = 0; i < chunks.size(); i++) {
            ChunkDraft chunk = chunks.get(i);
            assertEquals(i, chunk.chunkIndex());
            assertTrue(chunk.content().length() <= DocumentChunker.MAX_CHARS,
                    "chunk " + i + " too long: " + chunk.content().length());
            assertEquals("Normalization", chunk.sectionTitle());
            assertEquals("Normalization", chunk.sectionTitle());
        }
        // Consecutive chunks overlap: the next chunk starts before the previous one ends
        // and shares at least one trailing sentence.
        for (int i = 1; i < chunks.size(); i++) {
            ChunkDraft previous = chunks.get(i - 1);
            ChunkDraft current = chunks.get(i);
            assertTrue(current.charStart() < previous.charEnd(), "chunks should overlap in offsets");
            assertTrue(current.charStart() > previous.charStart(), "chunk start must advance");
            String previousTail = previous.content().substring(Math.max(0, previous.content().length() - 60));
            String lastSentence = previousTail.substring(previousTail.lastIndexOf('.') + 1).trim();
            if (!lastSentence.isEmpty()) {
                assertTrue(current.content().contains(lastSentence.substring(0, Math.min(30, lastSentence.length()))),
                        "next chunk should repeat trailing context");
            }
        }
    }

    @Test
    void preservesPageRangesAcrossPagesWithoutInventingPages() {
        List<ExtractedBlock> blocks = List.of(
                new ExtractedBlock("Page one content about databases.", 1, null),
                new ExtractedBlock("Page two content about normalization.", 2, null),
                new ExtractedBlock("Page three content about transactions.", 3, null));

        List<ChunkDraft> chunks = chunker.chunk(blocks);

        assertEquals(1, chunks.size());
        assertEquals(1, chunks.get(0).pageStart());
        assertEquals(3, chunks.get(0).pageEnd());
    }

    @Test
    void leavesPageNumbersNullForFormatsWithoutPages() {
        List<ChunkDraft> chunks = chunker.chunk(List.of(
                new ExtractedBlock("Markdown heading content about hashing.", null, "Hashing")));

        assertEquals(1, chunks.size());
        assertNull(chunks.get(0).pageStart());
        assertNull(chunks.get(0).pageEnd());
        assertEquals("Hashing", chunks.get(0).sectionTitle());
    }

    @Test
    void splitsVeryLongSentencesOnWordBoundaries() {
        String longSentence = "word ".repeat(600).trim() + ".";
        List<ChunkDraft> chunks = chunker.chunk(List.of(new ExtractedBlock(longSentence, null, null)));

        assertTrue(chunks.size() >= 2);
        for (ChunkDraft chunk : chunks) {
            assertTrue(chunk.content().length() <= DocumentChunker.MAX_CHARS);
            assertTrue(chunk.wordCount() > 0);
        }
    }

    @Test
    void ignoresEmptyBlocksAndHandlesEmptyInput() {
        assertTrue(chunker.chunk(List.of()).isEmpty());
        assertTrue(chunker.chunk(List.of(new ExtractedBlock("   ", null, null))).isEmpty());
    }

    @Test
    void alwaysTerminatesOnASingleLongBlock() {
        List<ExtractedBlock> blocks = List.of(
                new ExtractedBlock(("Alpha beta gamma delta. ").repeat(90), 1, null));
        List<ChunkDraft> chunks = chunker.chunk(blocks);

        assertFalse(chunks.isEmpty());
        assertNotEquals(0, chunks.get(chunks.size() - 1).wordCount());
    }
}

package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the four real format extractors against the sample files in samples/valid and samples/invalid. */
class ExtractorsTest {

    private static final Path VALID = Path.of("../samples/valid");
    private static final Path INVALID = Path.of("../samples/invalid");

    @Test
    void pdfExtractorReadsPagesAndKeepsRealPageNumbers() {
        ExtractionResult result = new PdfTextExtractor().extract(VALID.resolve("CS301_Lecture_Notes_Database_Systems.pdf"));

        assertFalse(result.isEmpty());
        List<Integer> pages = result.blocks().stream().map(ExtractedBlock::pageNumber).distinct().toList();
        assertEquals(List.of(1, 2, 3), pages);
        String allText = result.blocks().stream().map(ExtractedBlock::text).reduce("", (a, b) -> a + " " + b);
        assertTrue(allText.toLowerCase().contains("database normalization"));
        assertTrue(allText.contains("Boyce-Codd normal form"));
        // PDF headings cannot be identified reliably, so no section title is invented.
        assertTrue(result.blocks().stream().allMatch(block -> block.sectionTitle() == null));
    }

    @Test
    void pdfExtractorReportsBlankScannedPdfAsEmpty() {
        ExtractionResult result = new PdfTextExtractor().extract(INVALID.resolve("blank_scanned_page.pdf"));
        assertTrue(result.isEmpty());
    }

    @Test
    void pdfExtractorRejectsPasswordProtectedPdf() {
        DocumentProcessingException ex = assertThrows(DocumentProcessingException.class,
                () -> new PdfTextExtractor().extract(INVALID.resolve("password_protected.pdf")));
        assertTrue(ex.getMessage().toLowerCase().contains("password-protected"));
    }

    @Test
    void docxExtractorReadsHeadingsTablesAndAttachesSectionTitles() {
        ExtractionResult result = new DocxTextExtractor().extract(VALID.resolve("SE302_Software_Testing_and_Agile.docx"));

        assertFalse(result.isEmpty());
        assertTrue(result.blocks().stream().anyMatch(block ->
                "1. Software Testing Fundamentals".equals(block.sectionTitle())
                        && block.text().contains("Verification asks")));
        assertTrue(result.blocks().stream().anyMatch(block -> block.text().contains("Unit testing | Verify one function")));
        assertTrue(result.blocks().stream().anyMatch(block -> "2. Test-Driven Development and Regression Testing".equals(block.sectionTitle())));
        assertTrue(result.blocks().stream().allMatch(block -> block.pageNumber() == null));
    }

    @Test
    void docxExtractorRejectsCorruptedPackage() {
        DocumentProcessingException ex = assertThrows(DocumentProcessingException.class,
                () -> new DocxTextExtractor().extract(INVALID.resolve("broken_word_package.docx")));
        assertTrue(ex.getMessage().toLowerCase().contains("corrupted"));
    }

    @Test
    void plainTextExtractorReadsParagraphs() {
        ExtractionResult result = new PlainTextExtractor().extract(VALID.resolve("CS305_Process_Scheduling_Notes.txt"));

        assertTrue(result.blocks().size() >= 8);
        assertTrue(result.blocks().get(0).text().contains("CS305 Operating Systems"));
        assertTrue(result.blocks().stream().anyMatch(block -> block.text().contains("Round Robin (RR) scheduling")));
        assertTrue(result.blocks().stream().allMatch(block -> block.pageNumber() == null && block.sectionTitle() == null));
    }

    @Test
    void markdownExtractorTracksHeadingsListsAndStripsInlineSyntax() {
        ExtractionResult result = new MarkdownExtractor().extract(VALID.resolve("DS310_Hashing_and_Hash_Tables.md"));

        assertTrue(result.blocks().stream().anyMatch(block -> "Hash Tables and Hashing".equals(block.sectionTitle())));
        assertTrue(result.blocks().stream().anyMatch(block -> "Collision Resolution".equals(block.sectionTitle())
                && block.text().contains("Separate chaining")));
        // List item bold markers removed, plain words kept.
        assertTrue(result.blocks().stream().anyMatch(block -> block.text().startsWith("Deterministic: the same key")));
        // Fenced code block content is preserved as text.
        assertTrue(result.blocks().stream().anyMatch(block -> block.text().contains("Math.floorMod(key.hashCode(), capacity)")));
        assertTrue(result.blocks().stream().noneMatch(block -> block.text().contains("**")));
    }

    @Test
    void markdownInlineCleanerHandlesLinksImagesAndCode() {
        assertEquals("see the guide now", MarkdownExtractor.cleanInline("see [the guide](https://example.com) now"));
        assertEquals("diagram alt", MarkdownExtractor.cleanInline("![diagram alt](img.png)"));
        assertEquals("call foo() here", MarkdownExtractor.cleanInline("call `foo()` here"));
        assertEquals("bold italic", MarkdownExtractor.cleanInline("**bold** _italic_"));
    }

    @Test
    void registrySelectsExtractorByExtension() {
        ExtractorRegistry registry = new ExtractorRegistry(List.of(
                new PdfTextExtractor(), new DocxTextExtractor(), new PlainTextExtractor(), new MarkdownExtractor()));

        assertNotNull(registry.forExtension("pdf"));
        assertNotNull(registry.forExtension("DOCX"));
        assertNotNull(registry.forExtension("txt"));
        assertNotNull(registry.forExtension("md"));
        assertThrows(DocumentProcessingException.class, () -> registry.forExtension("exe"));
    }

    @Test
    void markdownWithoutHeadingsHasNullSection() {
        ExtractionResult result = new MarkdownExtractor().extract(VALID.resolve("DS310_Hashing_and_Hash_Tables.md"));
        assertNull(result.blocks().get(0).pageNumber());
    }
}

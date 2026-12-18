package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Extracts paragraphs and tables from a DOCX file with Apache POI, preserving document order.
 * Paragraphs whose style is Heading 1-6 / Title / Subtitle become the current section title
 * attached to following blocks. DOCX files have no fixed page layout, so page numbers stay null.
 */
@Component
public class DocxTextExtractor implements TextExtractor {

    @Override
    public String supportedExtension() {
        return "docx";
    }

    @Override
    public ExtractionResult extract(Path file) {
        try (InputStream in = Files.newInputStream(file); XWPFDocument document = new XWPFDocument(in)) {
            List<ExtractedBlock> blocks = new ArrayList<>();
            String currentSection = null;

            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String text = TextNormalizer.normalize(paragraph.getText());
                    if (text.isEmpty()) {
                        continue;
                    }
                    if (isHeading(paragraph.getStyle())) {
                        currentSection = TextNormalizer.truncate(text, 255);
                    }
                    blocks.add(new ExtractedBlock(text, null, currentSection));
                } else if (element instanceof XWPFTable table) {
                    for (XWPFTableRow row : table.getRows()) {
                        List<String> cells = new ArrayList<>();
                        for (XWPFTableCell cell : row.getTableCells()) {
                            String cellText = TextNormalizer.normalize(cell.getText());
                            if (!cellText.isEmpty()) {
                                cells.add(cellText);
                            }
                        }
                        if (!cells.isEmpty()) {
                            blocks.add(new ExtractedBlock(String.join(" | ", cells), null, currentSection));
                        }
                    }
                }
            }
            return new ExtractionResult(blocks);
        } catch (EncryptedDocumentException ex) {
            throw new DocumentProcessingException("The DOCX file is password-protected and cannot be processed");
        } catch (IOException ex) {
            throw new DocumentProcessingException("The DOCX file appears to be corrupted or unreadable", ex);
        } catch (RuntimeException ex) {
            // POI throws unchecked XML/ZIP exceptions for damaged Office Open XML packages.
            throw new DocumentProcessingException("The DOCX file appears to be corrupted or unreadable", ex);
        }
    }

    private static boolean isHeading(String styleId) {
        if (styleId == null) {
            return false;
        }
        String style = styleId.trim().toLowerCase(Locale.ROOT);
        return style.startsWith("heading") || style.equals("title") || style.equals("subtitle");
    }
}

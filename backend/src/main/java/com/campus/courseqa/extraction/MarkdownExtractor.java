package com.campus.courseqa.extraction;

import com.campus.courseqa.common.exception.DocumentProcessingException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts readable text from a Markdown (.md) file:
 * headings (#) become section titles that are attached to every following block,
 * list items become separate blocks, fenced code blocks are kept as text,
 * and inline markup (links, bold, inline code, images) is reduced to plain words.
 */
@Component
public class MarkdownExtractor implements TextExtractor {

    private static final Pattern HEADING = Pattern.compile("^(#{1,6})\\s+(.+?)\\s*#*$");
    private static final Pattern LIST_ITEM = Pattern.compile("^(?:[-*+]|\\d+[.)])\\s+(.*)$");
    private static final Pattern HORIZONTAL_RULE = Pattern.compile("^([-*_])(\\s*\\1){2,}$");
    private static final Pattern IMAGE = Pattern.compile("!\\[([^\\]]*)\\]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)\\]\\([^)]*\\)");
    private static final Pattern INLINE_CODE = Pattern.compile("`([^`]+)`");
    private static final Pattern BOLD = Pattern.compile("(\\*\\*|__)(.+?)\\1");
    private static final Pattern STRIKE = Pattern.compile("~~(.+?)~~");
    private static final Pattern ITALIC_STAR = Pattern.compile("\\*([^*]+)\\*");
    private static final Pattern ITALIC_UNDERSCORE = Pattern.compile("(?<!\\w)_([^_]+)_(?!\\w)");
    private static final Pattern BLOCKQUOTE = Pattern.compile("^>+\\s*");

    @Override
    public String supportedExtension() {
        return "md";
    }

    @Override
    public ExtractionResult extract(Path file) {
        String text;
        try {
            text = TextNormalizer.decodeUtf8Strict(Files.readAllBytes(file));
        } catch (IOException ex) {
            throw new DocumentProcessingException("The Markdown file could not be read", ex);
        }
        if (text.indexOf('\0') >= 0) {
            throw new DocumentProcessingException("The file appears to contain binary data, not plain text");
        }

        List<ExtractedBlock> blocks = new ArrayList<>();
        StringBuilder paragraph = new StringBuilder();
        String currentSection = null;
        boolean inCodeBlock = false;

        for (String rawLine : text.split("\\R", -1)) {
            String trimmed = rawLine.trim();

            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                flushParagraph(paragraph, blocks, currentSection);
                inCodeBlock = !inCodeBlock;
                continue;
            }
            if (inCodeBlock) {
                String code = TextNormalizer.normalize(rawLine);
                if (!code.isEmpty()) {
                    blocks.add(new ExtractedBlock(code, null, currentSection));
                }
                continue;
            }
            if (trimmed.isEmpty()) {
                flushParagraph(paragraph, blocks, currentSection);
                continue;
            }
            Matcher heading = HEADING.matcher(trimmed);
            if (heading.matches()) {
                flushParagraph(paragraph, blocks, currentSection);
                String title = cleanInline(heading.group(2));
                if (!title.isEmpty()) {
                    currentSection = TextNormalizer.truncate(title, 255);
                    blocks.add(new ExtractedBlock(title, null, currentSection));
                }
                continue;
            }
            if (HORIZONTAL_RULE.matcher(trimmed).matches()) {
                flushParagraph(paragraph, blocks, currentSection);
                continue;
            }
            Matcher listItem = LIST_ITEM.matcher(trimmed);
            if (listItem.matches()) {
                flushParagraph(paragraph, blocks, currentSection);
                String item = cleanInline(listItem.group(1));
                if (!item.isEmpty()) {
                    blocks.add(new ExtractedBlock(item, null, currentSection));
                }
                continue;
            }
            trimmed = BLOCKQUOTE.matcher(trimmed).replaceFirst("");
            String cleaned = cleanInline(trimmed);
            if (!cleaned.isEmpty()) {
                if (paragraph.length() > 0) {
                    paragraph.append(' ');
                }
                paragraph.append(cleaned);
            }
        }
        flushParagraph(paragraph, blocks, currentSection);
        return new ExtractionResult(blocks);
    }

    private static void flushParagraph(StringBuilder paragraph, List<ExtractedBlock> blocks, String section) {
        if (paragraph.length() > 0) {
            blocks.add(new ExtractedBlock(paragraph.toString(), null, section));
            paragraph.setLength(0);
        }
    }

    /** Removes Markdown inline syntax while keeping the human-readable words. */
    static String cleanInline(String raw) {
        String text = raw;
        text = INLINE_CODE.matcher(text).replaceAll("$1");
        text = IMAGE.matcher(text).replaceAll("$1");
        text = LINK.matcher(text).replaceAll("$1");
        text = BOLD.matcher(text).replaceAll("$2");
        text = STRIKE.matcher(text).replaceAll("$1");
        text = ITALIC_STAR.matcher(text).replaceAll("$1");
        text = ITALIC_UNDERSCORE.matcher(text).replaceAll("$1");
        return TextNormalizer.normalize(text);
    }
}

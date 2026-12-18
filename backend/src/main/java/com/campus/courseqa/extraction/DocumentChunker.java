package com.campus.courseqa.extraction;

import org.springframework.stereotype.Component;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Splits extracted blocks into overlapping, searchable knowledge chunks.
 *
 * <p>Algorithm (greedy sentence packing):
 * <ol>
 *   <li>Every block is normalised and cut into sentences using the JDK {@link BreakIterator}.</li>
 *   <li>Sentences longer than {@link #MAX_CHARS} are split on word boundaries.</li>
 *   <li>Sentences are packed in order into a chunk until adding the next one would exceed
 *       {@link #MAX_CHARS} characters (roughly 200 words — a good balance between focused
 *       answers and enough context).</li>
 *   <li>The next chunk starts with the trailing sentences of the previous chunk (up to
 *       {@link #OVERLAP_CHARS} characters) so a definition that crosses a boundary is not lost.</li>
 *   <li>Each chunk remembers its section title, PDF page range and character offsets taken
 *       from the source sentences — nothing is invented.</li>
 * </ol>
 */
@Component
public class DocumentChunker {

    /** Target maximum size of one chunk in characters (about 200 words). */
    public static final int MAX_CHARS = 1200;
    /** Trailing context repeated at the start of the following chunk. */
    public static final int OVERLAP_CHARS = 200;

    private static final Pattern WORD = Pattern.compile("\\S+");

    public List<ChunkDraft> chunk(List<ExtractedBlock> blocks) {
        List<Sentence> sentences = buildSentences(blocks);
        return packIntoChunks(sentences);
    }

    private List<Sentence> buildSentences(List<ExtractedBlock> blocks) {
        List<Sentence> sentences = new ArrayList<>();
        int offset = 0;
        for (ExtractedBlock block : blocks) {
            String text = TextNormalizer.normalize(block.text());
            if (text.isEmpty()) {
                continue;
            }
            int blockStart = offset;
            offset += text.length() + 2; // blocks are separated by a blank line in the full text

            BreakIterator iterator = BreakIterator.getSentenceInstance(Locale.ENGLISH);
            iterator.setText(text);
            int start = iterator.first();
            for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
                int s = start;
                int e = end;
                while (s < e && Character.isWhitespace(text.charAt(s))) s++;
                while (e > s && Character.isWhitespace(text.charAt(e - 1))) e--;
                if (e <= s) {
                    continue;
                }
                String sentence = text.substring(s, e);
                int sentenceStart = blockStart + s;
                if (sentence.length() <= MAX_CHARS) {
                    sentences.add(new Sentence(sentence, block.pageNumber(), block.sectionTitle(),
                            sentenceStart, sentenceStart + sentence.length()));
                } else {
                    splitLongSentence(sentence, sentenceStart, block, sentences);
                }
            }
        }
        return sentences;
    }

    /** Splits a sentence longer than MAX_CHARS between words so no chunk becomes oversized. */
    private void splitLongSentence(String sentence, int sentenceStart, ExtractedBlock block, List<Sentence> out) {
        Matcher matcher = WORD.matcher(sentence);
        int pieceStart = -1;
        int pieceEnd = -1;
        while (matcher.find()) {
            if (pieceStart < 0) {
                pieceStart = matcher.start();
                pieceEnd = matcher.end();
            } else if (matcher.end() - pieceStart <= MAX_CHARS) {
                pieceEnd = matcher.end();
            } else {
                out.add(new Sentence(sentence.substring(pieceStart, pieceEnd), block.pageNumber(),
                        block.sectionTitle(), sentenceStart + pieceStart, sentenceStart + pieceEnd));
                pieceStart = matcher.start();
                pieceEnd = matcher.end();
            }
        }
        if (pieceStart >= 0) {
            out.add(new Sentence(sentence.substring(pieceStart, pieceEnd), block.pageNumber(),
                    block.sectionTitle(), sentenceStart + pieceStart, sentenceStart + pieceEnd));
        }
    }

    private List<ChunkDraft> packIntoChunks(List<Sentence> sentences) {
        List<ChunkDraft> chunks = new ArrayList<>();
        int total = sentences.size();
        int start = 0;
        while (start < total) {
            int end = start;
            int length = 0;
            while (end < total) {
                int addition = sentences.get(end).text().length() + (end > start ? 1 : 0);
                if (end > start && length + addition > MAX_CHARS) {
                    break;
                }
                length += addition;
                end++;
                if (length >= MAX_CHARS) {
                    break;
                }
            }

            List<Sentence> slice = sentences.subList(start, end);
            StringBuilder content = new StringBuilder();
            Integer pageStart = null;
            Integer pageEnd = null;
            String section = null;
            for (Sentence sentence : slice) {
                if (content.length() > 0) {
                    content.append(' ');
                }
                content.append(sentence.text());
                if (sentence.page() != null) {
                    pageStart = pageStart == null ? sentence.page() : Math.min(pageStart, sentence.page());
                    pageEnd = pageEnd == null ? sentence.page() : Math.max(pageEnd, sentence.page());
                }
                if (section == null && sentence.section() != null) {
                    section = sentence.section();
                }
            }
            String chunkText = content.toString();
            chunks.add(new ChunkDraft(
                    chunks.size(),
                    chunkText,
                    section,
                    pageStart,
                    pageEnd,
                    slice.get(0).start(),
                    slice.get(slice.size() - 1).end(),
                    TextNormalizer.countWords(chunkText)));

            if (end >= total) {
                break;
            }
            // Overlap: begin the next chunk with the last sentences of this chunk (up to OVERLAP_CHARS).
            int nextStart = end;
            int overlapLength = 0;
            for (int k = end - 1; k >= start; k--) {
                int addition = sentences.get(k).text().length() + 1;
                if (overlapLength + addition > OVERLAP_CHARS) {
                    break;
                }
                overlapLength += addition;
                nextStart = k;
            }
            // Always make progress: if the chunk held a single sentence, start at the next one.
            start = (nextStart > start) ? nextStart : end;
        }
        return chunks;
    }

    private record Sentence(String text, Integer page, String section, int start, int end) {
    }
}

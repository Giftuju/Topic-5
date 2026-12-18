package com.campus.courseqa.knowledge;

import com.campus.courseqa.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns a natural-language question or keyword list into search terms.
 *
 * <p>Steps:
 * <ol>
 *   <li>trim and length-check the raw query;</li>
 *   <li>lower-case and tokenise on letters/digits only (punctuation, quotes and SQL/boolean
 *       operator characters can therefore never reach the database query);</li>
 *   <li>remove common English stopwords ("what", "is", "the", "explain", ...) so that a
 *       question like "What is database normalization?" searches for
 *       {@code database normalization};</li>
 *   <li>remove duplicates and cap at {@value #MAX_TERMS} terms;</li>
 *   <li>split terms into full-text terms (>= 3 chars, indexed by MySQL) and short terms
 *       (&lt; 3 chars, handled separately).</li>
 * </ol>
 */
@Component
public class QueryAnalyzer {

    public static final int MAX_QUERY_LENGTH = 500;
    /** MySQL InnoDB default innodb_ft_min_token_size = 3. */
    public static final int MIN_FULLTEXT_TERM_LENGTH = 3;
    public static final int MAX_TERMS = 12;
    /** MySQL InnoDB default innodb_ft_max_token_size = 84. */
    private static final int MAX_TERM_LENGTH = 84;

    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]+");

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "and", "or", "but", "if", "then", "than", "so", "of", "in", "on", "at", "to",
            "for", "from", "by", "with", "about", "into", "over", "under", "between", "among", "through",
            "during", "before", "after", "above", "below", "is", "are", "was", "were", "be", "been", "being",
            "am", "do", "does", "did", "doing", "done", "have", "has", "had", "having", "i", "me", "my", "we",
            "our", "you", "your", "he", "she", "it", "its", "they", "them", "their", "this", "that", "these",
            "those", "there", "here", "what", "which", "who", "whom", "whose", "when", "where", "why", "how",
            "can", "could", "should", "would", "may", "might", "must", "shall", "will", "not", "no", "yes",
            "please", "explain", "define", "describe", "tell", "give", "list", "show", "discuss", "state",
            "briefly", "simply", "help", "need", "want", "know", "let", "us", "also", "any", "some", "all",
            "each", "every", "more", "most", "other", "such", "only", "own", "same", "too", "very", "just",
            "etc", "like", "means", "meaning", "definition"
    );

    public QueryAnalysis analyze(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            throw new BadRequestException("EMPTY_QUERY", "Please enter a question or some keywords");
        }
        String raw = rawQuery.trim();
        if (raw.length() > MAX_QUERY_LENGTH) {
            throw new BadRequestException("QUERY_TOO_LONG",
                    "Your query must be at most " + MAX_QUERY_LENGTH + " characters");
        }

        List<String> allTerms = contentTerms(raw);
        if (allTerms.isEmpty()) {
            throw new BadRequestException("NO_SEARCHABLE_TERMS",
                    "Your question only contains common words. Try adding a topic or keyword, for example 'database normalization'");
        }
        List<String> terms = allTerms.size() > MAX_TERMS ? List.copyOf(allTerms.subList(0, MAX_TERMS)) : allTerms;

        List<String> fullTextTerms = new ArrayList<>();
        List<String> shortTerms = new ArrayList<>();
        for (String term : terms) {
            if (term.length() >= MIN_FULLTEXT_TERM_LENGTH) {
                fullTextTerms.add(term);
            } else {
                shortTerms.add(term);
            }
        }
        String normalizedQuery = String.join(" ", terms);
        return new QueryAnalysis(raw, normalizedQuery, terms, List.copyOf(fullTextTerms), List.copyOf(shortTerms));
    }

    /**
     * Lower-cases the text, keeps only letter/digit tokens, removes stopwords and duplicates
     * while preserving the original order. Also used to analyse FAQ questions and keywords.
     */
    public static List<String> contentTerms(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        Set<String> terms = new LinkedHashSet<>();
        Matcher matcher = TOKEN.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String token = matcher.group();
            if (token.length() > MAX_TERM_LENGTH) {
                token = token.substring(0, MAX_TERM_LENGTH);
            }
            if (!STOPWORDS.contains(token)) {
                terms.add(token);
            }
        }
        return List.copyOf(terms);
    }
}

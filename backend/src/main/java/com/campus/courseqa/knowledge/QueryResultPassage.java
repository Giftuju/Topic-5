package com.campus.courseqa.knowledge;

import com.campus.courseqa.document.CourseDocument;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Snapshot of one ranked passage shown for a query (table: query_result_passages).
 * Links to chunk/document become NULL if the source is deleted (ON DELETE SET NULL), while
 * the snapshot columns keep the historical result readable.
 */
@Entity
@Table(name = "query_result_passages")
public class QueryResultPassage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "query_history_id", nullable = false)
    private QueryHistory queryHistory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chunk_id")
    private KnowledgeChunk chunk;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private CourseDocument document;

    @Column(name = "rank_position", nullable = false)
    private int rankPosition;

    @Column(nullable = false)
    private double score;

    @Column(name = "matched_terms", length = 500)
    private String matchedTerms;

    @Column(name = "passage_text", nullable = false, columnDefinition = "TEXT")
    private String passageText;

    @Column(name = "document_title_snapshot", nullable = false, length = 200)
    private String documentTitleSnapshot;

    @Column(name = "course_code_snapshot", length = 20)
    private String courseCodeSnapshot;

    @Column(name = "section_title_snapshot", length = 255)
    private String sectionTitleSnapshot;

    @Column(name = "page_start_snapshot")
    private Integer pageStartSnapshot;

    @Column(name = "page_end_snapshot")
    private Integer pageEndSnapshot;

    @Column(name = "chunk_index_snapshot")
    private Integer chunkIndexSnapshot;

    protected QueryResultPassage() {
    }

    public QueryResultPassage(QueryHistory queryHistory, KnowledgeChunk chunk, CourseDocument document,
                              int rankPosition, double score, String matchedTerms, String passageText,
                              String documentTitleSnapshot, String courseCodeSnapshot, String sectionTitleSnapshot,
                              Integer pageStartSnapshot, Integer pageEndSnapshot, Integer chunkIndexSnapshot) {
        this.queryHistory = queryHistory;
        this.chunk = chunk;
        this.document = document;
        this.rankPosition = rankPosition;
        this.score = score;
        this.matchedTerms = matchedTerms;
        this.passageText = passageText;
        this.documentTitleSnapshot = documentTitleSnapshot;
        this.courseCodeSnapshot = courseCodeSnapshot;
        this.sectionTitleSnapshot = sectionTitleSnapshot;
        this.pageStartSnapshot = pageStartSnapshot;
        this.pageEndSnapshot = pageEndSnapshot;
        this.chunkIndexSnapshot = chunkIndexSnapshot;
    }

    public Long getId() { return id; }
    public QueryHistory getQueryHistory() { return queryHistory; }
    public KnowledgeChunk getChunk() { return chunk; }
    public CourseDocument getDocument() { return document; }
    public int getRankPosition() { return rankPosition; }
    public double getScore() { return score; }
    public String getMatchedTerms() { return matchedTerms; }
    public String getPassageText() { return passageText; }
    public String getDocumentTitleSnapshot() { return documentTitleSnapshot; }
    public String getCourseCodeSnapshot() { return courseCodeSnapshot; }
    public String getSectionTitleSnapshot() { return sectionTitleSnapshot; }
    public Integer getPageStartSnapshot() { return pageStartSnapshot; }
    public Integer getPageEndSnapshot() { return pageEndSnapshot; }
    public Integer getChunkIndexSnapshot() { return chunkIndexSnapshot; }
}

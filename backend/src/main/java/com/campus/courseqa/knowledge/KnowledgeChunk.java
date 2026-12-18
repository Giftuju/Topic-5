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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One searchable passage of a document (table: knowledge_chunks).
 * A document has many chunks (1:N); chunks are deleted with their document (ON DELETE CASCADE).
 * The FULLTEXT index ft_chunks_content covers (content, section_title).
 */
@Entity
@Table(name = "knowledge_chunks")
public class KnowledgeChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private CourseDocument document;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @Column(name = "section_title", length = 255)
    private String sectionTitle;

    @Column(name = "page_start")
    private Integer pageStart;

    @Column(name = "page_end")
    private Integer pageEnd;

    @Column(name = "char_start", nullable = false)
    private int charStart;

    @Column(name = "char_end", nullable = false)
    private int charEnd;

    @Column(name = "word_count", nullable = false)
    private int wordCount;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected KnowledgeChunk() {
    }

    public KnowledgeChunk(CourseDocument document, int chunkIndex, String sectionTitle, Integer pageStart,
                          Integer pageEnd, int charStart, int charEnd, int wordCount, String content) {
        this.document = document;
        this.chunkIndex = chunkIndex;
        this.sectionTitle = sectionTitle;
        this.pageStart = pageStart;
        this.pageEnd = pageEnd;
        this.charStart = charStart;
        this.charEnd = charEnd;
        this.wordCount = wordCount;
        this.content = content;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public CourseDocument getDocument() { return document; }
    public int getChunkIndex() { return chunkIndex; }
    public String getSectionTitle() { return sectionTitle; }
    public Integer getPageStart() { return pageStart; }
    public Integer getPageEnd() { return pageEnd; }
    public int getCharStart() { return charStart; }
    public int getCharEnd() { return charEnd; }
    public int getWordCount() { return wordCount; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
}

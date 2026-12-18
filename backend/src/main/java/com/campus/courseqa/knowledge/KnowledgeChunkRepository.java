package com.campus.courseqa.knowledge;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {

    /**
     * Stage 1 of retrieval: MySQL InnoDB FULLTEXT index in BOOLEAN MODE.
     * The boolean query is built by QueryAnalyzer from sanitised alphanumeric terms only,
     * each followed by '*' so that prefixes match inflected forms (normaliz* -> normalize,
     * normalized, normalization). MATCH(...) returns an IDF-weighted relevance score.
     */
    @Query(value = """
            SELECT c.id AS chunkId, c.document_id AS documentId, d.title AS documentTitle,
                   d.course_id AS courseId, co.code AS courseCode, co.name AS courseName,
                   c.section_title AS sectionTitle, c.page_start AS pageStart, c.page_end AS pageEnd,
                   c.chunk_index AS chunkIndex, c.content AS content, c.word_count AS wordCount,
                   MATCH(c.content, c.section_title) AGAINST (:booleanQuery IN BOOLEAN MODE) AS ftScore
            FROM knowledge_chunks c
            JOIN course_documents d ON d.id = c.document_id
            JOIN courses co ON co.id = d.course_id
            WHERE d.status = 'READY'
              AND MATCH(c.content, c.section_title) AGAINST (:booleanQuery IN BOOLEAN MODE) > 0
            ORDER BY ftScore DESC, c.id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<ChunkSearchRow> findFullTextCandidates(@Param("booleanQuery") String booleanQuery,
                                                @Param("limit") int limit);

    @Query(value = """
            SELECT c.id AS chunkId, c.document_id AS documentId, d.title AS documentTitle,
                   d.course_id AS courseId, co.code AS courseCode, co.name AS courseName,
                   c.section_title AS sectionTitle, c.page_start AS pageStart, c.page_end AS pageEnd,
                   c.chunk_index AS chunkIndex, c.content AS content, c.word_count AS wordCount,
                   MATCH(c.content, c.section_title) AGAINST (:booleanQuery IN BOOLEAN MODE) AS ftScore
            FROM knowledge_chunks c
            JOIN course_documents d ON d.id = c.document_id
            JOIN courses co ON co.id = d.course_id
            WHERE d.status = 'READY'
              AND d.course_id = :courseId
              AND MATCH(c.content, c.section_title) AGAINST (:booleanQuery IN BOOLEAN MODE) > 0
            ORDER BY ftScore DESC, c.id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<ChunkSearchRow> findFullTextCandidatesByCourse(@Param("booleanQuery") String booleanQuery,
                                                        @Param("courseId") Long courseId,
                                                        @Param("limit") int limit);

    /**
     * Fallback candidate lookup used only when every query term is shorter than MySQL's
     * minimum indexed token length (3 characters, e.g. "AI" or "DB"). LIKE cannot use the
     * FULLTEXT index, so candidates are verified with word-boundary matching and ranked in Java.
     */
    @Query(value = """
            SELECT c.id AS chunkId, c.document_id AS documentId, d.title AS documentTitle,
                   d.course_id AS courseId, co.code AS courseCode, co.name AS courseName,
                   c.section_title AS sectionTitle, c.page_start AS pageStart, c.page_end AS pageEnd,
                   c.chunk_index AS chunkIndex, c.content AS content, c.word_count AS wordCount,
                   CAST(0.0 AS DOUBLE) AS ftScore
            FROM knowledge_chunks c
            JOIN course_documents d ON d.id = c.document_id
            JOIN courses co ON co.id = d.course_id
            WHERE d.status = 'READY'
              AND LOWER(c.content) LIKE CONCAT('%', :term, '%')
            ORDER BY c.id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<ChunkSearchRow> findLikeCandidates(@Param("term") String lowerTerm, @Param("limit") int limit);

    @Query(value = """
            SELECT c.id AS chunkId, c.document_id AS documentId, d.title AS documentTitle,
                   d.course_id AS courseId, co.code AS courseCode, co.name AS courseName,
                   c.section_title AS sectionTitle, c.page_start AS pageStart, c.page_end AS pageEnd,
                   c.chunk_index AS chunkIndex, c.content AS content, c.word_count AS wordCount,
                   CAST(0.0 AS DOUBLE) AS ftScore
            FROM knowledge_chunks c
            JOIN course_documents d ON d.id = c.document_id
            JOIN courses co ON co.id = d.course_id
            WHERE d.status = 'READY'
              AND d.course_id = :courseId
              AND LOWER(c.content) LIKE CONCAT('%', :term, '%')
            ORDER BY c.id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<ChunkSearchRow> findLikeCandidatesByCourse(@Param("term") String lowerTerm,
                                                    @Param("courseId") Long courseId,
                                                    @Param("limit") int limit);

    /**
     * Bulk-deletes all chunks of a document. flushAutomatically writes pending inserts first;
     * clearAutomatically detaches entities so no stale KnowledgeChunk stays in the persistence
     * context while its parent document is deleted or replaced.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM KnowledgeChunk c WHERE c.document.id = :documentId")
    int deleteByDocumentId(@Param("documentId") Long documentId);

    Page<KnowledgeChunk> findByDocumentIdOrderByChunkIndexAsc(Long documentId, Pageable pageable);

    long countByDocumentId(Long documentId);
}

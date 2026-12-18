package com.campus.courseqa.knowledge;

/**
 * Read-only projection of a full-text candidate row (chunk + document + course + MySQL score).
 * Getter names match the column aliases of the native queries in {@link KnowledgeChunkRepository}.
 */
public interface ChunkSearchRow {
    Long getChunkId();
    Long getDocumentId();
    String getDocumentTitle();
    Long getCourseId();
    String getCourseCode();
    String getCourseName();
    String getSectionTitle();
    Integer getPageStart();
    Integer getPageEnd();
    Integer getChunkIndex();
    String getContent();
    Integer getWordCount();
    Double getFtScore();
}

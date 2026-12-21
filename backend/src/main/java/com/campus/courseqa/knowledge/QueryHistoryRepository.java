package com.campus.courseqa.knowledge;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface QueryHistoryRepository extends JpaRepository<QueryHistory, Long> {

    Page<QueryHistory> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    /** CR-5B: the signed-in user's history entries that were searched with this course filter. */
    Page<QueryHistory> findByUserIdAndCourseIdOrderByCreatedAtDesc(Long userId, Long courseId, Pageable pageable);

    @Query("SELECT h FROM QueryHistory h JOIN FETCH h.user LEFT JOIN FETCH h.course WHERE h.id = :id")
    Optional<QueryHistory> findWithDetailsById(@Param("id") Long id);

    long countByResultCountAndFaqMatchCount(int resultCount, int faqMatchCount);

    long countByCreatedAtAfter(Instant moment);

    /** Most frequent queries across all students (aggregated, no student identity exposed). */
    @Query("SELECT new com.campus.courseqa.knowledge.PopularQueryRow("
            + "h.normalizedQuery, MIN(h.queryText), COUNT(h), "
            + "SUM(CASE WHEN h.resultCount = 0 AND h.faqMatchCount = 0 THEN 1L ELSE 0L END), "
            + "MAX(h.createdAt)) "
            + "FROM QueryHistory h GROUP BY h.normalizedQuery "
            + "ORDER BY COUNT(h) DESC, MAX(h.createdAt) DESC")
    List<PopularQueryRow> findPopularQueries(Pageable pageable);

    /** Queries that returned neither an FAQ match nor a passage — knowledge gaps to address. */
    @Query("SELECT new com.campus.courseqa.knowledge.PopularQueryRow("
            + "h.normalizedQuery, MIN(h.queryText), COUNT(h), "
            + "SUM(CASE WHEN h.resultCount = 0 AND h.faqMatchCount = 0 THEN 1L ELSE 0L END), "
            + "MAX(h.createdAt)) "
            + "FROM QueryHistory h WHERE h.resultCount = 0 AND h.faqMatchCount = 0 "
            + "GROUP BY h.normalizedQuery ORDER BY COUNT(h) DESC, MAX(h.createdAt) DESC")
    List<PopularQueryRow> findUnansweredQueries(Pageable pageable);
}

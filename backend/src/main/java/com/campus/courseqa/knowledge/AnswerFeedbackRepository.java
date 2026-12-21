package com.campus.courseqa.knowledge;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AnswerFeedbackRepository extends JpaRepository<AnswerFeedback, Long> {

    Optional<AnswerFeedback> findByQueryHistoryId(Long queryHistoryId);

    List<AnswerFeedback> findByQueryHistoryIdIn(Collection<Long> queryHistoryIds);

    long countByHelpful(boolean helpful);

    List<AnswerFeedback> findTop5ByOrderByUpdatedAtDesc();

    /**
     * CR-5A (instructor view): every feedback row with its history entry and (optional) course in
     * one query, newest feedback first. {@code LowSatisfactionService} groups these rows into
     * Low-Satisfaction Questions and applies the instructor/admin scope rules.
     */
    @Query("SELECT f FROM AnswerFeedback f JOIN FETCH f.queryHistory h LEFT JOIN FETCH h.course "
            + "ORDER BY f.updatedAt DESC, f.id DESC")
    List<AnswerFeedback> findAllWithHistoryAndCourse();
}

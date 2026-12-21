package com.campus.courseqa.knowledge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AnswerFeedbackRepository extends JpaRepository<AnswerFeedback, Long> {

    Optional<AnswerFeedback> findByQueryHistoryId(Long queryHistoryId);

    List<AnswerFeedback> findByQueryHistoryIdIn(Collection<Long> queryHistoryIds);

    long countByHelpful(boolean helpful);

    List<AnswerFeedback> findTop5ByOrderByUpdatedAtDesc();
}

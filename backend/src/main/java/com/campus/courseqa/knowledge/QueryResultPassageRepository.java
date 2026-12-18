package com.campus.courseqa.knowledge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QueryResultPassageRepository extends JpaRepository<QueryResultPassage, Long> {

    List<QueryResultPassage> findByQueryHistoryIdOrderByRankPositionAsc(Long queryHistoryId);
}

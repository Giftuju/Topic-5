package com.campus.courseqa.faq;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FaqRepository extends JpaRepository<Faq, Long> {

    @Query("SELECT f FROM Faq f LEFT JOIN FETCH f.course LEFT JOIN FETCH f.document "
            + "LEFT JOIN FETCH f.createdBy ORDER BY f.priority DESC, f.id ASC")
    List<Faq> findAllWithDetails();

    @Query("SELECT f FROM Faq f LEFT JOIN FETCH f.course LEFT JOIN FETCH f.document "
            + "LEFT JOIN FETCH f.createdBy WHERE f.active = true ORDER BY f.priority DESC, f.id ASC")
    List<Faq> findActiveWithDetails();

    @Query("SELECT f FROM Faq f LEFT JOIN FETCH f.course LEFT JOIN FETCH f.document "
            + "LEFT JOIN FETCH f.createdBy WHERE f.id = :id")
    Optional<Faq> findWithDetailsById(@Param("id") Long id);

    long countByCourseId(Long courseId);

    long countByDocumentId(Long documentId);

    boolean existsByDocumentId(Long documentId);

    long countByCreatedById(Long createdBy);
}

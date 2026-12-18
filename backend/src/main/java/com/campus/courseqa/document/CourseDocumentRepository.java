package com.campus.courseqa.document;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseDocumentRepository extends JpaRepository<CourseDocument, Long> {

    @Query("SELECT d FROM CourseDocument d JOIN FETCH d.course c JOIN FETCH c.category "
            + "JOIN FETCH d.uploadedBy ORDER BY d.createdAt DESC")
    List<CourseDocument> findAllWithDetails();

    @Query("SELECT d FROM CourseDocument d JOIN FETCH d.course c JOIN FETCH c.category "
            + "JOIN FETCH d.uploadedBy WHERE d.id = :id")
    Optional<CourseDocument> findWithDetailsById(@Param("id") Long id);

    @Query("SELECT d FROM CourseDocument d JOIN FETCH d.course c JOIN FETCH c.category "
            + "JOIN FETCH d.uploadedBy WHERE c.id = :courseId AND d.status = :status "
            + "ORDER BY d.createdAt DESC")
    List<CourseDocument> findByCourseIdAndStatusWithDetails(@Param("courseId") Long courseId,
                                                            @Param("status") DocumentStatus status);

    long countByCourseId(Long courseId);

    long countByCourseIdAndStatus(Long courseId, DocumentStatus status);

    long countByUploadedById(Long uploadedById);

    long countByStatus(DocumentStatus status);

    List<CourseDocument> findTop5ByOrderByCreatedAtDesc();
}

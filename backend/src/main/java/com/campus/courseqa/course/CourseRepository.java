package com.campus.courseqa.course;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {

    /** JOIN FETCH loads category and instructor in the same SQL query, avoiding the N+1 select problem. */
    @Query("SELECT c FROM Course c JOIN FETCH c.category JOIN FETCH c.instructor ORDER BY c.code")
    List<Course> findAllWithDetails();

    @Query("SELECT c FROM Course c JOIN FETCH c.category JOIN FETCH c.instructor WHERE c.id = :id")
    Optional<Course> findWithDetailsById(@Param("id") Long id);

    @Query("SELECT c FROM Course c JOIN FETCH c.category JOIN FETCH c.instructor "
            + "WHERE c.instructor.id = :instructorId ORDER BY c.code")
    List<Course> findByInstructorIdWithDetails(@Param("instructorId") Long instructorId);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);

    long countByCategoryId(Long categoryId);

    boolean existsByInstructorId(Long instructorId);
}

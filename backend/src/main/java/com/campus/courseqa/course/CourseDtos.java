package com.campus.courseqa.course;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request and response bodies for categories and courses. */
public final class CourseDtos {

    private CourseDtos() {
    }

    public record CategoryRequest(
            @NotBlank(message = "Category name is required")
            @Size(max = 100, message = "Category name must be at most 100 characters")
            String name,

            @Size(max = 500, message = "Description must be at most 500 characters")
            String description
    ) {
    }

    public record CategoryResponse(Long id, String name, String description, long courseCount,
                                   Instant createdAt, Instant updatedAt) {
    }

    public record CourseRequest(
            @NotBlank(message = "Course code is required")
            @Size(max = 20, message = "Course code must be at most 20 characters")
            @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9 _-]*$",
                    message = "Course code may only contain letters, digits, spaces, '-' and '_'")
            String code,

            @NotBlank(message = "Course name is required")
            @Size(max = 150, message = "Course name must be at most 150 characters")
            String name,

            @Size(max = 1000, message = "Description must be at most 1000 characters")
            String description,

            @NotNull(message = "Category is required")
            Long categoryId,

            @NotNull(message = "Instructor is required")
            Long instructorId
    ) {
    }

    public record CourseResponse(Long id, String code, String name, String description,
                                 Long categoryId, String categoryName,
                                 Long instructorId, String instructorName,
                                 long documentCount, long readyDocumentCount,
                                 Instant createdAt, Instant updatedAt) {
    }
}

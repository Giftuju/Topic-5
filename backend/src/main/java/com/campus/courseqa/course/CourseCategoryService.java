package com.campus.courseqa.course;

import com.campus.courseqa.common.exception.ConflictException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.course.CourseDtos.CategoryRequest;
import com.campus.courseqa.course.CourseDtos.CategoryResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Course category management (Admin-only operations are enforced by the controller). */
@Service
public class CourseCategoryService {

    private final CourseCategoryRepository categoryRepository;
    private final CourseRepository courseRepository;

    public CourseCategoryService(CourseCategoryRepository categoryRepository, CourseRepository courseRepository) {
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("A category named '" + name + "' already exists");
        }
        CourseCategory category = new CourseCategory(name, trimToNull(request.description()));
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        CourseCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found"));
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("A category named '" + name + "' already exists");
        }
        category.setName(name);
        category.setDescription(trimToNull(request.description()));
        // saveAndFlush runs the @PreUpdate callback now, so the response carries the new updatedAt.
        return toResponse(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public void delete(Long id) {
        CourseCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found"));
        long courseCount = courseRepository.countByCategoryId(id);
        if (courseCount > 0) {
            throw new ConflictException("Cannot delete category '" + category.getName() + "': "
                    + courseCount + " course(s) still belong to it. Move or delete those courses first");
        }
        categoryRepository.delete(category);
    }

    private CategoryResponse toResponse(CourseCategory category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription(),
                courseRepository.countByCategoryId(category.getId()),
                category.getCreatedAt(), category.getUpdatedAt());
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

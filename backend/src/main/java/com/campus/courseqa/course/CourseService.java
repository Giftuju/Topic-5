package com.campus.courseqa.course;

import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.ConflictException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.course.CourseDtos.CourseRequest;
import com.campus.courseqa.course.CourseDtos.CourseResponse;
import com.campus.courseqa.document.CourseDocumentRepository;
import com.campus.courseqa.document.DocumentStatus;
import com.campus.courseqa.faq.FaqRepository;
import com.campus.courseqa.security.CurrentUser;
import com.campus.courseqa.user.Role;
import com.campus.courseqa.user.User;
import com.campus.courseqa.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Course catalogue business logic: browsing for all users, management by administrators. */
@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final CourseCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CourseDocumentRepository documentRepository;
    private final FaqRepository faqRepository;
    private final CurrentUser currentUser;

    public CourseService(CourseRepository courseRepository, CourseCategoryRepository categoryRepository,
                         UserRepository userRepository, CourseDocumentRepository documentRepository,
                         FaqRepository faqRepository, CurrentUser currentUser) {
        this.courseRepository = courseRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.documentRepository = documentRepository;
        this.faqRepository = faqRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> list(Long categoryId, Long instructorId) {
        return courseRepository.findAllWithDetails().stream()
                .filter(course -> categoryId == null || course.getCategory().getId().equals(categoryId))
                .filter(course -> instructorId == null || course.getInstructor().getId().equals(instructorId))
                .map(this::toResponse)
                .toList();
    }

    /** Courses assigned to the signed-in instructor — used to populate the upload course selector. */
    @Transactional(readOnly = true)
    public List<CourseResponse> listMine() {
        return courseRepository.findByInstructorIdWithDetails(currentUser.id()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CourseResponse get(Long id) {
        return toResponse(findWithDetails(id));
    }

    @Transactional
    public CourseResponse create(CourseRequest request) {
        String code = normalizeCode(request.code());
        if (courseRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("A course with code '" + code + "' already exists");
        }
        CourseCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BadRequestException("Selected category does not exist"));
        User instructor = requireInstructor(request.instructorId());
        Course course = new Course(code, request.name().trim(), trimToNull(request.description()),
                category, instructor);
        return toResponse(courseRepository.save(course));
    }

    @Transactional
    public CourseResponse update(Long id, CourseRequest request) {
        Course course = findWithDetails(id);
        String code = normalizeCode(request.code());
        if (courseRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("A course with code '" + code + "' already exists");
        }
        CourseCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BadRequestException("Selected category does not exist"));
        User instructor = requireInstructor(request.instructorId());
        course.setCode(code);
        course.setName(request.name().trim());
        course.setDescription(trimToNull(request.description()));
        course.setCategory(category);
        course.setInstructor(instructor);
        // saveAndFlush runs the @PreUpdate callback now, so the response carries the new updatedAt.
        return toResponse(courseRepository.saveAndFlush(course));
    }

    @Transactional
    public void delete(Long id) {
        Course course = findWithDetails(id);
        long documentCount = documentRepository.countByCourseId(id);
        long faqCount = faqRepository.countByCourseId(id);
        if (documentCount > 0 || faqCount > 0) {
            throw new ConflictException("Cannot delete course '" + course.getCode()
                    + "': it still has " + documentCount + " document(s) and " + faqCount
                    + " FAQ(s). Delete or move them first");
        }
        courseRepository.delete(course);
    }

    private Course findWithDetails(Long id) {
        return courseRepository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Course not found"));
    }

    private User requireInstructor(Long instructorId) {
        User user = userRepository.findById(instructorId)
                .orElseThrow(() -> new BadRequestException("Selected instructor does not exist"));
        if (user.getRole() != Role.INSTRUCTOR) {
            throw new BadRequestException("Selected user must have the INSTRUCTOR role");
        }
        return user;
    }

    private CourseResponse toResponse(Course course) {
        long documentCount = documentRepository.countByCourseId(course.getId());
        long readyCount = documentRepository.countByCourseIdAndStatus(course.getId(), DocumentStatus.READY);
        return new CourseResponse(
                course.getId(), course.getCode(), course.getName(), course.getDescription(),
                course.getCategory().getId(), course.getCategory().getName(),
                course.getInstructor().getId(), course.getInstructor().getFullName(),
                documentCount, readyCount, course.getCreatedAt(), course.getUpdatedAt());
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

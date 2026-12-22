package com.campus.courseqa.faq;

import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.ConflictException;
import com.campus.courseqa.common.exception.ForbiddenException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.common.exception.UnauthorizedException;
import com.campus.courseqa.course.Course;
import com.campus.courseqa.course.CourseRepository;
import com.campus.courseqa.document.CourseDocument;
import com.campus.courseqa.document.CourseDocumentRepository;
import com.campus.courseqa.faq.FaqDtos.FaqRequest;
import com.campus.courseqa.faq.FaqDtos.FaqResponse;
import com.campus.courseqa.security.CurrentUser;
import com.campus.courseqa.security.UserPrincipal;
import com.campus.courseqa.user.Role;
import com.campus.courseqa.user.User;
import com.campus.courseqa.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * FAQ browsing and maintenance.
 *
 * <p>Scope rules (enforced here, not only in the UI):
 * <ul>
 *   <li>Students only ever see active FAQs.</li>
 *   <li>When a course filter is given ({@link #listActive(Long, Long)}), only FAQs whose
 *       {@code course_id} equals that course are returned; general (course-less) FAQs are
 *       returned only when no course filter is applied (CR-5B: only that course's FAQs are
 *       recalled, so cross-course or unscoped content never leaks into a scoped answer).</li>
 *   <li>An instructor may create FAQs only for courses assigned to them, and may edit/delete
 *       an FAQ only if they created it or it belongs to one of their courses.</li>
 *   <li>An administrator may manage every FAQ, including general (course-less) FAQs.</li>
 *   <li>Within one scope (a course, or general for administrators) a question can exist only
 *       once: creating or editing an FAQ whose normalised question equals another FAQ's question
 *       in the same scope is rejected with 409 {@code CONFLICT} (CR-5A duplicate handling for
 *       "convert to FAQ" and normal FAQ maintenance).</li>
 * </ul>
 */
@Service
public class FaqService {

    private final FaqRepository faqRepository;
    private final CourseRepository courseRepository;
    private final CourseDocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final CurrentUser currentUser;

    public FaqService(FaqRepository faqRepository, CourseRepository courseRepository,
                      CourseDocumentRepository documentRepository, UserRepository userRepository,
                      CurrentUser currentUser) {
        this.faqRepository = faqRepository;
        this.courseRepository = courseRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.currentUser = currentUser;
    }

    /**
     * Active FAQs visible to students (optionally filtered by course or document).
     * CR-5B: a course filter is strict — only FAQs belonging to that course are returned;
     * general FAQs (course_id NULL) appear only when no course filter is given.
     */
    @Transactional(readOnly = true)
    public List<FaqResponse> listActive(Long courseId, Long documentId) {
        currentUser.require();
        if (courseId != null && !courseRepository.existsById(courseId)) {
            throw new BadRequestException("INVALID_COURSE_FILTER", "Selected course does not exist");
        }
        return faqRepository.findActiveWithDetails().stream()
                .filter(faq -> courseId == null || (faq.getCourse() != null
                        && faq.getCourse().getId().equals(courseId)))
                .filter(faq -> documentId == null || (faq.getDocument() != null
                        && faq.getDocument().getId().equals(documentId)))
                .map(FaqResponse::from)
                .toList();
    }

    /** Management list: everything for ADMIN; own courses' and own FAQs for INSTRUCTOR. */
    @Transactional(readOnly = true)
    public List<FaqResponse> listForManagement(Long courseId, String query) {
        UserPrincipal principal = currentUser.require();
        requireMaintainerRole(principal);
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return faqRepository.findAllWithDetails().stream()
                .filter(faq -> canViewInManagement(faq, principal))
                .filter(faq -> courseId == null || (faq.getCourse() != null
                        && faq.getCourse().getId().equals(courseId)))
                .filter(faq -> needle.isEmpty()
                        || faq.getQuestion().toLowerCase(Locale.ROOT).contains(needle)
                        || faq.getAnswer().toLowerCase(Locale.ROOT).contains(needle))
                .map(FaqResponse::from)
                .toList();
    }

    @Transactional
    public FaqResponse create(FaqRequest request) {
        UserPrincipal principal = currentUser.require();
        requireMaintainerRole(principal);
        Course course = resolveCourse(request.courseId(), principal);
        CourseDocument document = resolveDocument(request.documentId(), course);
        if (document != null) {
            course = document.getCourse();
        }
        requireUniqueQuestion(request.question(), course == null ? null : course.getId(), null);
        User creator = userRepository.findById(principal.getId())
                .orElseThrow(() -> new UnauthorizedException("User account no longer exists"));
        Faq faq = new Faq(course, document, request.question().trim(), request.answer().trim(),
                trimToNull(request.keywords()), request.priority() == null ? 0 : request.priority(),
                request.active() == null || request.active(), creator);
        return FaqResponse.from(faqRepository.save(faq));
    }

    @Transactional
    public FaqResponse update(Long id, FaqRequest request) {
        UserPrincipal principal = currentUser.require();
        requireMaintainerRole(principal);
        Faq faq = findWithDetails(id);
        requireManageAccess(faq, principal);

        Course course = resolveCourse(request.courseId(), principal);
        CourseDocument document = resolveDocument(request.documentId(), course);
        if (document != null) {
            course = document.getCourse();
        }
        requireUniqueQuestion(request.question(), course == null ? null : course.getId(), faq.getId());
        faq.setCourse(course);
        faq.setDocument(document);
        faq.setQuestion(request.question().trim());
        faq.setAnswer(request.answer().trim());
        faq.setKeywords(trimToNull(request.keywords()));
        faq.setPriority(request.priority() == null ? 0 : request.priority());
        if (request.active() != null) {
            faq.setActive(request.active());
        }
        // saveAndFlush runs the @PreUpdate callback now, so the response carries the new updatedAt.
        return FaqResponse.from(faqRepository.saveAndFlush(faq));
    }

    @Transactional
    public void delete(Long id) {
        UserPrincipal principal = currentUser.require();
        requireMaintainerRole(principal);
        Faq faq = findWithDetails(id);
        requireManageAccess(faq, principal);
        faqRepository.delete(faq);
    }

    /** Validates the target course and the caller's right to maintain FAQs for it. */
    private Course resolveCourse(Long courseId, UserPrincipal principal) {
        if (courseId == null) {
            if (principal.getRole() != Role.ADMIN) {
                throw new ForbiddenException("Only administrators can create general FAQs that are not tied to a course");
            }
            return null;
        }
        Course course = courseRepository.findWithDetailsById(courseId)
                .orElseThrow(() -> new BadRequestException("Selected course does not exist"));
        if (principal.getRole() == Role.INSTRUCTOR
                && !course.getInstructor().getId().equals(principal.getId())) {
            throw new ForbiddenException("You can only maintain FAQs for courses assigned to you");
        }
        return course;
    }

    /**
     * CR-5A duplicate handling: within one scope (one course, or general FAQs for administrators)
     * a question may exist only once. Questions are compared after normalisation (case,
     * punctuation and repeated spaces are ignored). An existing inactive FAQ still blocks a
     * duplicate — it can simply be re-activated by editing it. {@code excludeId} lets an FAQ keep
     * its own question when it is edited.
     */
    private void requireUniqueQuestion(String question, Long courseId, Long excludeId) {
        String key = FaqQuestionNormalizer.normalize(question);
        for (Faq existing : faqRepository.findAllWithDetails()) {
            if (excludeId != null && excludeId.equals(existing.getId())) {
                continue;
            }
            Long existingCourseId = existing.getCourse() == null ? null : existing.getCourse().getId();
            if (Objects.equals(existingCourseId, courseId)
                    && FaqQuestionNormalizer.normalize(existing.getQuestion()).equals(key)) {
                throw new ConflictException("An FAQ with this question already exists"
                        + (courseId == null ? " as a general FAQ" : " for this course")
                        + " (FAQ #" + existing.getId() + ")");
            }
        }
    }

    /** Validates the optional linked document: it must exist and belong to the chosen course. */
    private CourseDocument resolveDocument(Long documentId, Course course) {
        if (documentId == null) {
            return null;
        }
        CourseDocument document = documentRepository.findWithDetailsById(documentId)
                .orElseThrow(() -> new BadRequestException("Selected document does not exist"));
        if (course != null && !document.getCourse().getId().equals(course.getId())) {
            throw new BadRequestException("The selected document does not belong to the selected course");
        }
        return document;
    }

    private Faq findWithDetails(Long id) {
        return faqRepository.findWithDetailsById(id)
                .orElseThrow(() -> new NotFoundException("FAQ not found"));
    }

    private static void requireMaintainerRole(UserPrincipal principal) {
        if (principal.getRole() != Role.INSTRUCTOR && principal.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Only instructors and administrators can maintain FAQs");
        }
    }

    private static boolean canViewInManagement(Faq faq, UserPrincipal principal) {
        if (principal.getRole() == Role.ADMIN) {
            return true;
        }
        boolean createdByMe = faq.getCreatedBy().getId().equals(principal.getId());
        boolean myCourse = faq.getCourse() != null
                && faq.getCourse().getInstructor().getId().equals(principal.getId());
        return createdByMe || myCourse;
    }

    private static void requireManageAccess(Faq faq, UserPrincipal principal) {
        if (principal.getRole() == Role.ADMIN) {
            return;
        }
        boolean createdByMe = faq.getCreatedBy().getId().equals(principal.getId());
        boolean myCourse = faq.getCourse() != null
                && faq.getCourse().getInstructor().getId().equals(principal.getId());
        if (!createdByMe && !myCourse) {
            throw new ForbiddenException("You can only manage FAQs within your own courses");
        }
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

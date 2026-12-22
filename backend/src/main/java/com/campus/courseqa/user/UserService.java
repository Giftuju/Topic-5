package com.campus.courseqa.user;

import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.ConflictException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.course.CourseRepository;
import com.campus.courseqa.document.CourseDocumentRepository;
import com.campus.courseqa.faq.FaqRepository;
import com.campus.courseqa.security.CurrentUser;
import com.campus.courseqa.user.UserDtos.CreateUserRequest;
import com.campus.courseqa.user.UserDtos.ResetPasswordRequest;
import com.campus.courseqa.user.UserDtos.UpdateUserRequest;
import com.campus.courseqa.user.UserDtos.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Administrator user management: create accounts, change roles, disable accounts,
 * reset passwords and delete accounts that no longer own any data.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final CourseRepository courseRepository;
    private final CourseDocumentRepository documentRepository;
    private final FaqRepository faqRepository;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, CurrentUser currentUser,
                       CourseRepository courseRepository, CourseDocumentRepository documentRepository,
                       FaqRepository faqRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.courseRepository = courseRepository;
        this.documentRepository = documentRepository;
        this.faqRepository = faqRepository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list(Role role, String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return userRepository.findAll().stream()
                .filter(user -> role == null || user.getRole() == role)
                .filter(user -> needle.isEmpty()
                        || user.getUsername().toLowerCase(Locale.ROOT).contains(needle)
                        || user.getFullName().toLowerCase(Locale.ROOT).contains(needle)
                        || user.getEmail().toLowerCase(Locale.ROOT).contains(needle))
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email '" + email + "' is already registered");
        }
        User user = new User(username, email, passwordEncoder.encode(request.password()),
                request.fullName().trim(), request.role());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        boolean isSelf = user.getId().equals(currentUser.id());
        boolean roleChanged = user.getRole() != request.role();
        boolean beingDisabled = user.isActive() && !request.active();

        if (isSelf && (roleChanged || beingDisabled)) {
            throw new BadRequestException("You cannot change your own role or disable your own account");
        }
        // Never allow the system to end up with zero active administrators.
        if (user.getRole() == Role.ADMIN && user.isActive() && (roleChanged || beingDisabled)) {
            long otherActiveAdmins = userRepository.countByRoleAndActiveTrue(Role.ADMIN) - 1;
            if (otherActiveAdmins == 0) {
                throw new ConflictException("At least one active administrator account must remain");
            }
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Email '" + email + "' is already registered to another account");
        }
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setRole(request.role());
        user.setActive(request.active());
        // saveAndFlush runs the @PreUpdate callback now, so the response carries the new updatedAt.
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Transactional
    public void delete(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.getId().equals(currentUser.id())) {
            throw new BadRequestException("You cannot delete your own account");
        }
        long courseCount = courseRepository.countByInstructorId(id);
        if (courseCount > 0) {
            throw new ConflictException("Cannot delete user: they are assigned to " + courseCount
                    + " course(s). Reassign the courses or disable the account instead");
        }
        long documentCount = documentRepository.countByUploadedById(id);
        if (documentCount > 0) {
            throw new ConflictException("Cannot delete user: they own " + documentCount
                    + " uploaded document(s). Disable the account instead");
        }
        long faqCount = faqRepository.countByCreatedById(id);
        if (faqCount > 0) {
            throw new ConflictException("Cannot delete user: they authored " + faqCount
                    + " FAQ(s). Disable the account instead");
        }
        userRepository.delete(user);
    }
}

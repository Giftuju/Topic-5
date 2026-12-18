package com.campus.courseqa.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/** Request and response bodies for administrator user management. */
public final class UserDtos {

    private UserDtos() {
    }

    public record CreateUserRequest(
            @NotBlank(message = "Username is required")
            @Size(min = 3, max = 50, message = "Username must be 3-50 characters")
            @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9._-]*$",
                    message = "Username may only contain letters, digits, '.', '_' and '-'")
            String username,

            @NotBlank(message = "Email is required")
            @Email(message = "Email address is not valid")
            @Size(max = 120, message = "Email must be at most 120 characters")
            String email,

            @NotBlank(message = "Full name is required")
            @Size(max = 100, message = "Full name must be at most 100 characters")
            String fullName,

            @NotBlank(message = "Password is required")
            @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
            String password,

            @NotNull(message = "Role is required")
            Role role
    ) {
    }

    public record UpdateUserRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email address is not valid")
            @Size(max = 120, message = "Email must be at most 120 characters")
            String email,

            @NotBlank(message = "Full name is required")
            @Size(max = 100, message = "Full name must be at most 100 characters")
            String fullName,

            @NotNull(message = "Role is required")
            Role role,

            @NotNull(message = "Active flag is required")
            Boolean active
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "New password is required")
            @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
            String newPassword
    ) {
    }

    public record UserResponse(Long id, String username, String email, String fullName, String role,
                               boolean active, Instant createdAt, Instant updatedAt) {
        public static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getFullName(),
                    user.getRole().name(), user.isActive(), user.getCreatedAt(), user.getUpdatedAt());
        }
    }
}

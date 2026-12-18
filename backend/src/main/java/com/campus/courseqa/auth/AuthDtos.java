package com.campus.courseqa.auth;

import com.campus.courseqa.user.PasswordPolicy;
import com.campus.courseqa.user.User;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Request and response bodies used by the authentication endpoints. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Username is required")
            @Size(max = 50, message = "Username is too long")
            String username,

            @NotBlank(message = "Password is required")
            @Size(max = 100, message = "Password is too long")
            String password
    ) {
    }

    /** Safe public view of a user — never contains the password hash. */
    public record UserInfo(Long id, String username, String fullName, String email, String role) {
        public static UserInfo from(User user) {
            return new UserInfo(user.getId(), user.getUsername(), user.getFullName(),
                    user.getEmail(), user.getRole().name());
        }
    }

    public record LoginResponse(String token, String tokenType, long expiresInSeconds, UserInfo user) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,

            @NotBlank(message = "New password is required")
            @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
            String newPassword
    ) {
    }
}

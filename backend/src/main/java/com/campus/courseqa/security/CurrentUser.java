package com.campus.courseqa.security;

import com.campus.courseqa.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Convenience accessor for the authenticated user of the current request.
 * Services call {@link #require()} instead of reading SecurityContextHolder directly.
 */
@Component
public class CurrentUser {

    public UserPrincipal require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new UnauthorizedException("Authentication is required");
        }
        return principal;
    }

    public Long id() {
        return require().getId();
    }
}

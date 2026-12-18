package com.campus.courseqa.auth;

import com.campus.courseqa.auth.AuthDtos.ChangePasswordRequest;
import com.campus.courseqa.auth.AuthDtos.LoginRequest;
import com.campus.courseqa.auth.AuthDtos.LoginResponse;
import com.campus.courseqa.auth.AuthDtos.UserInfo;
import com.campus.courseqa.common.exception.BadRequestException;
import com.campus.courseqa.common.exception.NotFoundException;
import com.campus.courseqa.common.exception.UnauthorizedException;
import com.campus.courseqa.security.CurrentUser;
import com.campus.courseqa.security.JwtService;
import com.campus.courseqa.security.UserPrincipal;
import com.campus.courseqa.user.User;
import com.campus.courseqa.user.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for signing in, reading the current profile and changing a password. */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService,
                       UserRepository userRepository, PasswordEncoder passwordEncoder, CurrentUser currentUser) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    /**
     * Verifies the username/password pair through Spring Security (which checks the BCrypt hash
     * and the active flag) and returns a signed JWT on success. The same generic message is used
     * for every failure so attackers cannot tell whether a username exists.
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            User user = userRepository.findById(principal.getId())
                    .orElseThrow(() -> new UnauthorizedException("Invalid username or password"));
            String token = jwtService.generateToken(principal);
            return new LoginResponse(token, "Bearer", jwtService.getExpirationSeconds(), UserInfo.from(user));
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("Invalid username or password");
        }
    }

    @Transactional(readOnly = true)
    public UserInfo currentUserInfo() {
        User user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new NotFoundException("User account no longer exists"));
        return UserInfo.from(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new NotFoundException("User account no longer exists"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("INVALID_CURRENT_PASSWORD", "Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("SAME_PASSWORD", "New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }
}

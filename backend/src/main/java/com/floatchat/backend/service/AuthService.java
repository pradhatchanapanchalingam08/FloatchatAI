package com.floatchat.backend.service;

import com.floatchat.backend.dto.AuthResponse;
import com.floatchat.backend.dto.LoginRequest;
import com.floatchat.backend.dto.RegisterRequest;
import com.floatchat.backend.exception.DuplicateResourceException;
import com.floatchat.backend.exception.TooManyRequestsException;
import com.floatchat.backend.model.Role;
import com.floatchat.backend.model.User;
import com.floatchat.backend.repository.UserRepository;
import com.floatchat.backend.security.JwtService;
import com.floatchat.backend.security.LoginRateLimiter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Registration and login. Failed logins are rate-limited and everything is audited. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final LoginRateLimiter rateLimiter;
    private final AuditService audit;

    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        // Self-registration can never create an ADMIN; admins are provisioned via /admin/users.
        Role role = request.getRole() == Role.RESEARCHER ? Role.RESEARCHER : Role.STUDENT;

        User saved = userRepository.save(User.builder()
                .fullName(request.getFullName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .preferredLang("en")
                .active(true)
                .build());
        audit.record(email, "REGISTER", "New " + role + " account");
        return buildAuthResponse(saved);
    }

    public AuthResponse login(LoginRequest request, String clientIp) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String key = clientIp + "|" + email;
        if (rateLimiter.isBlocked(key)) {
            throw new TooManyRequestsException("Too many failed login attempts. Please wait a few minutes and try again.");
        }
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.getPassword()));
        } catch (BadCredentialsException e) {
            rateLimiter.recordFailure(key);
            audit.record(email, "LOGIN_FAILED", "ip=" + clientIp);
            throw e;
        }
        rateLimiter.reset(key);
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalStateException("User vanished after authentication"));
        audit.record(email, "LOGIN", "ip=" + clientIp);
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", user.getRole().name());
        claims.put("userId", user.getId());
        return AuthResponse.builder()
                .token(jwtService.generateToken(user, claims))
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .preferredLang(user.getPreferredLang())
                .build();
    }
}

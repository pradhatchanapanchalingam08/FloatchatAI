package com.floatchat.backend.controller;

import com.floatchat.backend.dto.AuthResponse;
import com.floatchat.backend.dto.LoginRequest;
import com.floatchat.backend.dto.RegisterRequest;
import com.floatchat.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        // forward-headers-strategy=framework makes getRemoteAddr() honour X-Forwarded-For from the nginx proxy
        return ResponseEntity.ok(authService.login(request, http.getRemoteAddr()));
    }
}

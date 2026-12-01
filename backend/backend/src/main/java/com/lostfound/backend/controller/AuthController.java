package com.lostfound.backend.controller;

import com.lostfound.backend.dto.LoginRequest;
import com.lostfound.backend.dto.RegisterRequest;
import com.lostfound.backend.dto.ResetPasswordRequest;
import com.lostfound.backend.dto.SendOtpRequest;
import com.lostfound.backend.dto.VerifyOtpRequest;
import com.lostfound.backend.service.AuthService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public String register(
            @RequestBody RegisterRequest request
    ) {
        log.info("Received /auth/register request for email: {}", request != null ? request.getEmail() : "null");
        String res = authService.register(request);
        log.info("Successfully registered user: {}", request != null ? request.getEmail() : "null");
        return res;
    }

    @PostMapping("/login")
    public Map<String, String> login(
            @RequestBody LoginRequest request
    ) {
        log.info("Received /auth/login request for email: {}", request != null ? request.getEmail() : "null");
        Map<String, String> result = authService.login(request);
        log.info("Login successful for email: {}", request != null ? request.getEmail() : "null");
        return result;
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(
            @RequestBody SendOtpRequest request
    ) {
        log.info("Received /auth/forgot-password request for email: {}", request != null ? request.getEmail() : "null");
        return authService.forgotPassword(request);
    }

    @PostMapping("/verify-reset-otp")
    public Map<String, String> verifyResetOtp(
            @RequestBody VerifyOtpRequest request
    ) {
        log.info("Received /auth/verify-reset-otp request for email: {}", request != null ? request.getEmail() : "null");
        return authService.verifyResetOtp(request);
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(
            @RequestBody ResetPasswordRequest request
    ) {
        log.info("Received /auth/reset-password request for email: {}", request != null ? request.getEmail() : "null");
        return authService.resetPassword(request);
    }

    @ExceptionHandler(RuntimeException.class)
    public org.springframework.http.ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) {
        log.error("Authentication error: {}", ex.getMessage());
        return org.springframework.http.ResponseEntity
                .status(org.springframework.http.HttpStatus.BAD_REQUEST)
                .body(Map.of("error", ex.getMessage()));
    }
}
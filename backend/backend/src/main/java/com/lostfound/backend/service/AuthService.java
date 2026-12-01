package com.lostfound.backend.service;

import com.lostfound.backend.dto.LoginRequest;
import com.lostfound.backend.dto.RegisterRequest;
import com.lostfound.backend.dto.ResetPasswordRequest;
import com.lostfound.backend.dto.SendOtpRequest;
import com.lostfound.backend.dto.VerifyOtpRequest;
import com.lostfound.backend.model.Otp;
import com.lostfound.backend.model.User;
import com.lostfound.backend.repository.OtpRepository;
import com.lostfound.backend.repository.UserRepository;
import com.lostfound.backend.security.JwtUtil;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Map;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    private final OtpRepository otpRepository;

    private final OtpService otpService;

    private final PasswordEncoder passwordEncoder;

    private final JwtUtil jwtUtil;

    public String register(RegisterRequest request) {
        String email = request.getEmail() == null ? "" : request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (email.isEmpty()) {
            throw new RuntimeException("Email is required");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(email)
                .phone(request.getPhone())
                .password(
                        passwordEncoder.encode(request.getPassword())
                )
                .location(request.getLocation())
                .role("USER")
                .isVerified(false)
                .createdAt(new Date())
                .build();

        userRepository.save(user);

        return "User Registered Successfully";
    }

    public Map<String, String> login(LoginRequest request) {
        String rawEmail = request != null && request.getEmail() != null ? request.getEmail().trim() : "";
        String cleanEmail = rawEmail.toLowerCase();

        if (rawEmail.isEmpty()) {
            throw new RuntimeException("Email is required");
        }
        if (request == null || request.getPassword() == null || request.getPassword().isEmpty()) {
            throw new RuntimeException("Password is required");
        }

        User user = userRepository.findByEmail(cleanEmail)
                .or(() -> userRepository.findByEmail(rawEmail))
                .orElseThrow(() ->
                        new RuntimeException("No account registered with email: " + rawEmail));

        if (!user.isVerified()) {
            throw new RuntimeException("Account is not verified. Please verify your OTP code first.");
        }

        boolean matches = passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
        );

        if (!matches) {
            throw new RuntimeException("Invalid Password");
        }

        return Map.of(
                "token",
                jwtUtil.generateToken(user.getEmail()),

                "userId",
                user.getId(),

                "role",
                user.getRole()
        );
    }

    public Map<String, String> forgotPassword(SendOtpRequest request) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        if (email.isEmpty()) {
            throw new RuntimeException("Email is required");
        }
        otpService.sendPasswordResetOtp(email);
        return Map.of("message", "Password reset code sent to your email");
    }

    public Map<String, String> verifyResetOtp(VerifyOtpRequest request) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        String otp = request.getOtp() != null ? request.getOtp().trim() : "";
        if (email.isEmpty() || otp.isEmpty()) {
            throw new RuntimeException("Email and OTP are required");
        }
        otpService.verifyResetOtp(new VerifyOtpRequest(email, otp));
        return Map.of("message", "OTP verified successfully");
    }

    public Map<String, String> resetPassword(ResetPasswordRequest request) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        String otp = request.getOtp() != null ? request.getOtp().trim() : "";
        String newPassword = request.getNewPassword();

        if (email.isEmpty()) {
            throw new RuntimeException("Email is required");
        }
        if (otp.isEmpty()) {
            throw new RuntimeException("OTP code is required");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Otp otpEntity = otpRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("OTP not found or expired"));

        if (otpEntity.isExpired()) {
            throw new RuntimeException("OTP has expired. Please request a new code.");
        }
        if (!otpEntity.getOtp().equals(otp)) {
            throw new RuntimeException("Invalid OTP code");
        }

        // Encrypt updated password using BCrypt PasswordEncoder
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setVerified(true);
        userRepository.save(user);

        // Delete used OTP so it cannot be reused
        otpRepository.delete(otpEntity);

        return Map.of("message", "Password reset successfully. You can now login with your new password.");
    }
}

package com.lostfound.backend.service;

import com.lostfound.backend.dto.VerifyOtpRequest;
import com.lostfound.backend.model.Otp;
import com.lostfound.backend.model.User;
import com.lostfound.backend.repository.OtpRepository;
import com.lostfound.backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.Date;
import java.security.SecureRandom;

@Service
@RequiredArgsConstructor

public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpRepository otpRepository;

    private final EmailService emailService;

    private final UserRepository userRepository;

    public String sendOtp(String email) {
        String cleanEmail = email != null ? email.trim().toLowerCase() : "";
        String otp = String.valueOf(100000 + RANDOM.nextInt(900000));

        Otp otpEntity = otpRepository.findByEmail(cleanEmail)
                .orElse(Otp.builder().email(cleanEmail).build());

        otpEntity.setOtp(otp);
        otpEntity.setCreatedAt(new Date());

        otpRepository.save(otpEntity);
        emailService.sendOtpEmail(cleanEmail, otp);

        return "OTP sent successfully";
    }

    public String sendPasswordResetOtp(String email) {
        String cleanEmail = email != null ? email.trim().toLowerCase() : "";
        if (cleanEmail.isEmpty()) {
            throw new RuntimeException("Email is required");
        }

        userRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new RuntimeException("No account registered with this email address"));

        String otp = String.valueOf(100000 + RANDOM.nextInt(900000));

        Otp otpEntity = otpRepository.findByEmail(cleanEmail)
                .orElse(Otp.builder().email(cleanEmail).build());

        otpEntity.setOtp(otp);
        otpEntity.setCreatedAt(new Date());

        otpRepository.save(otpEntity);
        emailService.sendPasswordResetEmail(cleanEmail, otp);

        return "Password reset OTP sent to your email";
    }

    public String verifyResetOtp(VerifyOtpRequest request) {
        String cleanEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        String cleanOtp = request.getOtp() != null ? request.getOtp().trim() : "";

        Otp otp = otpRepository.findByEmail(cleanEmail)
                .orElseThrow(() -> new RuntimeException("OTP not found or expired"));

        if (otp.isExpired()) {
            throw new RuntimeException("OTP has expired. Please request a new code.");
        }
        if (!otp.getOtp().equals(cleanOtp)) {
            throw new RuntimeException("Invalid OTP code");
        }

        return "OTP verified successfully";
    }

    public String verifyOtp(
            VerifyOtpRequest request
    ) {
        String cleanEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        String cleanOtp = request.getOtp() != null ? request.getOtp().trim() : "";

        Otp otp = otpRepository.findByEmail(cleanEmail)
                .orElseThrow(() ->
                        new RuntimeException(
                                "OTP not found"
                        ));

        if (otp.isExpired()) {
            throw new RuntimeException("OTP has expired. Please request a new code.");
        }
        if (!otp.getOtp().equals(cleanOtp)) {

            throw new RuntimeException(
                    "Invalid OTP"
            );
        }

        User user = userRepository
                .findByEmail(cleanEmail)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        ));

        user.setVerified(true);

        userRepository.save(user);

        otpRepository.delete(otp);

        return "OTP verified successfully";
    }
}

package com.lostfound.backend.service;

import lombok.RequiredArgsConstructor;

import org.springframework.mail.SimpleMailMessage;

import org.springframework.mail.javamail.JavaMailSender;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor

public class EmailService {

    private final JavaMailSender mailSender;

    public void sendOtpEmail(
            String toEmail,
            String otp
    ) {

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setTo(toEmail);

        message.setSubject(
                "Lost & Found OTP Verification"
        );

        message.setText(
                "Your OTP is: " + otp
        );

        mailSender.send(message);
    }

    public void sendPasswordResetEmail(
            String toEmail,
            String otp
    ) {

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setTo(toEmail);

        message.setSubject(
                "Find-It - Password Reset Verification Code"
        );

        message.setText(
                "Hello,\n\n" +
                "You requested to reset your password for your Find-It account.\n\n" +
                "Your 6-digit verification code is: " + otp + "\n\n" +
                "This code will expire in 10 minutes. If you did not request this password reset, please ignore this email.\n\n" +
                "Best regards,\n" +
                "Find-It Campus Support Team"
        );

        mailSender.send(message);
    }
}
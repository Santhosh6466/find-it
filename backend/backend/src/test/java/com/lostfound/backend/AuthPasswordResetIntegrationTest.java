package com.lostfound.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lostfound.backend.dto.LoginRequest;
import com.lostfound.backend.dto.ResetPasswordRequest;
import com.lostfound.backend.dto.SendOtpRequest;
import com.lostfound.backend.dto.VerifyOtpRequest;
import com.lostfound.backend.model.Otp;
import com.lostfound.backend.model.User;
import com.lostfound.backend.repository.OtpRepository;
import com.lostfound.backend.repository.UserRepository;
import com.lostfound.backend.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class AuthPasswordResetIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OtpRepository otpRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private EmailService emailService;

    private final String TEST_EMAIL = "resettest@student.univ.edu";

    @BeforeEach
    void setUp() {
        otpRepository.deleteAll();
        userRepository.findByEmail(TEST_EMAIL).ifPresent(userRepository::delete);

        User user = User.builder()
                .fullName("Reset Test User")
                .email(TEST_EMAIL)
                .phone("9876543210")
                .password(passwordEncoder.encode("OldPassword123!"))
                .location("Campus Library")
                .role("USER")
                .isVerified(true)
                .createdAt(new Date())
                .build();
        userRepository.save(user);

        doNothing().when(emailService).sendPasswordResetEmail(anyString(), anyString());
        doNothing().when(emailService).sendOtpEmail(anyString(), anyString());
    }

    @Test
    void testForgotPassword_Success() throws Exception {
        SendOtpRequest request = new SendOtpRequest();
        request.setEmail(TEST_EMAIL);

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password reset code sent to your email"));

        assertTrue(otpRepository.findByEmail(TEST_EMAIL).isPresent());
        Otp otp = otpRepository.findByEmail(TEST_EMAIL).get();
        assertNotNull(otp.getOtp());
        assertEquals(6, otp.getOtp().length());
    }

    @Test
    void testForgotPassword_NonExistentEmail_ThrowsException() throws Exception {
        SendOtpRequest request = new SendOtpRequest();
        request.setEmail("unknown_user_999@univ.edu");

        mockMvc.perform(post("/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("No account registered with this email address"));
    }

    @Test
    void testVerifyResetOtp_SuccessAndFailure() throws Exception {
        Otp otp = Otp.builder()
                .email(TEST_EMAIL)
                .otp("654321")
                .createdAt(new Date())
                .build();
        otpRepository.save(otp);

        // Valid OTP
        VerifyOtpRequest validReq = new VerifyOtpRequest();
        validReq.setEmail(TEST_EMAIL);
        validReq.setOtp("654321");

        mockMvc.perform(post("/auth/verify-reset-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("OTP verified successfully"));

        // Invalid OTP
        VerifyOtpRequest invalidReq = new VerifyOtpRequest();
        invalidReq.setEmail(TEST_EMAIL);
        invalidReq.setOtp("000000");

        mockMvc.perform(post("/auth/verify-reset-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid OTP code"));
    }

    @Test
    void testResetPassword_WithEncryptionAndLoginCheck() throws Exception {
        Otp otp = Otp.builder()
                .email(TEST_EMAIL)
                .otp("889900")
                .createdAt(new Date())
                .build();
        otpRepository.save(otp);

        ResetPasswordRequest resetReq = ResetPasswordRequest.builder()
                .email(TEST_EMAIL)
                .otp("889900")
                .newPassword("BrandNewSecurePass456#")
                .build();

        mockMvc.perform(post("/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resetReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password reset successfully. You can now login with your new password."));

        // 1. Verify encrypted password stored in database
        User updatedUser = userRepository.findByEmail(TEST_EMAIL).orElseThrow();
        assertNotEquals("BrandNewSecurePass456#", updatedUser.getPassword(), "Password must not be stored in plain text");
        assertTrue(passwordEncoder.matches("BrandNewSecurePass456#", updatedUser.getPassword()), "BCrypt passwordEncoder must match new password");
        assertFalse(passwordEncoder.matches("OldPassword123!", updatedUser.getPassword()), "Old password must no longer match");

        // 2. Verify OTP was deleted
        assertFalse(otpRepository.findByEmail(TEST_EMAIL).isPresent(), "OTP must be deleted after use");

        // 3. Verify user can now log in with the new password
        LoginRequest loginReq = new LoginRequest(TEST_EMAIL, "BrandNewSecurePass456#");
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.userId").isString());

        // 4. Verify login with old password fails
        LoginRequest oldLoginReq = new LoginRequest(TEST_EMAIL, "OldPassword123!");
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(oldLoginReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Password"));
    }
}


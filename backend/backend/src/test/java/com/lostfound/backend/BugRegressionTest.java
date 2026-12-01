package com.lostfound.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lostfound.backend.dto.*;
import com.lostfound.backend.model.*;
import com.lostfound.backend.model.enums.*;
import com.lostfound.backend.repository.*;
import com.lostfound.backend.security.JwtUtil;
import com.lostfound.backend.service.*;
import com.lostfound.backend.utils.AuthUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BugRegressionTest {
    private AuthUtil auth;
    private UserRepository users;
    private ReportRepository reports;
    private ClaimRepository claims;
    private NotificationRepository notifications;
    private PasswordEncoder encoder;
    private OtpRepository otps;
    private OtpService otpService;
    private AuthService authService;
    private ClaimService claimService;

    @BeforeEach
    void setUp() {
        auth = mock(AuthUtil.class);
        users = mock(UserRepository.class);
        reports = mock(ReportRepository.class);
        claims = mock(ClaimRepository.class);
        notifications = mock(NotificationRepository.class);
        encoder = mock(PasswordEncoder.class);
        otps = mock(OtpRepository.class);
        otpService = new OtpService(otps, mock(EmailService.class), users);
        authService = new AuthService(users, otps, otpService, encoder, mock(JwtUtil.class));
        claimService = new ClaimService(auth, claims, reports, mock(ConversationRepository.class),
                users, mock(NotificationService.class), mock(SimpMessagingTemplate.class));
    }

    private void currentUser(String id) {
        when(auth.getCurrentUser()).thenReturn(User.builder().id(id).fullName(id).build());
    }

    private Claim handover(ClaimStatus status) {
        Claim claim = Claim.builder().id("claim").reportId("report").ownerId("owner")
                .founderId("finder").status(status).build();
        when(claims.findById("claim")).thenReturn(Optional.of(claim));
        when(reports.findById("report")).thenReturn(Optional.of(Report.builder().id("report")
                .reportedBy("finder").type(ReportType.FOUND).status(ReportStatus.CLAIMED).build()));
        return claim;
    }

    @Test
    void profileMutationsCannotTargetAnotherAccount() {
        currentUser("attacker");
        ProfileService service = new ProfileService(users, encoder, auth);
        ChangePasswordRequest password = new ChangePasswordRequest();
        password.setUserId("victim");
        assertThrows(AccessDeniedException.class, () -> service.updateProfile("victim", new UpdateProfileRequest()));
        assertThrows(AccessDeniedException.class, () -> service.deleteAccount("victim"));
        assertThrows(AccessDeniedException.class, () -> service.changePassword(password));
        verifyNoInteractions(users);
    }

    @Test
    void ownerCanStillUpdateTheirOwnProfile() {
        currentUser("owner");
        User user = User.builder().id("owner").build();
        when(users.findById("owner")).thenReturn(Optional.of(user));
        UpdateProfileRequest request = new UpdateProfileRequest();
        request.setFullName("Updated Name");
        new ProfileService(users, encoder, auth).updateProfile("owner", request);
        verify(users).save(user);
        assertEquals("Updated Name", user.getFullName());
    }

    @Test
    void passwordAndHandoverHashesAreNotSerialized() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        User user = User.builder().id("owner").password("stored-bcrypt-hash").build();
        assertFalse(mapper.readTree(mapper.writeValueAsString(user)).has("password"));
        assertEquals("stored-bcrypt-hash", user.getPassword());
        Claim claim = Claim.builder().id("claim").handoverCodeHash("secret-hash").build();
        assertFalse(mapper.readTree(mapper.writeValueAsString(claim)).has("handoverCodeHash"));
    }

    @Test
    void notificationsCannotBeReadOrChangedByAnotherUser() {
        currentUser("attacker");
        NotificationService service = new NotificationService(notifications, mock(SimpMessagingTemplate.class), auth);
        Notification notification = Notification.builder().id("notification").userId("victim").isRead(false).build();
        when(notifications.findById("notification")).thenReturn(Optional.of(notification));
        assertThrows(AccessDeniedException.class, () -> service.getUserNotifications("victim"));
        assertThrows(AccessDeniedException.class, () -> service.markAsRead("notification"));
        assertFalse(notification.getIsRead());
        verify(notifications, never()).save(any());
    }

    @Test
    void ownerCanReadTheirOwnNotifications() {
        currentUser("owner");
        Notification notification = Notification.builder().id("notification").userId("owner").isRead(false).build();
        when(notifications.findById("notification")).thenReturn(Optional.of(notification));
        new NotificationService(notifications, mock(SimpMessagingTemplate.class), auth).markAsRead("notification");
        assertTrue(notification.getIsRead());
        verify(notifications).save(notification);
    }

    @Test
    void expiredOtpCannotVerifyAccountOrResetPassword() {
        Otp expired = Otp.builder().email("student@example.com").otp("123456")
                .createdAt(new Date(System.currentTimeMillis() - 11 * 60 * 1000L)).build();
        when(otps.findByEmail(expired.getEmail())).thenReturn(Optional.of(expired));
        when(users.findByEmail(expired.getEmail())).thenReturn(Optional.of(User.builder().id("owner").build()));
        VerifyOtpRequest verify = new VerifyOtpRequest(expired.getEmail(), expired.getOtp());
        assertThrows(RuntimeException.class, () -> otpService.verifyOtp(verify));
        assertThrows(RuntimeException.class, () -> otpService.verifyResetOtp(verify));
        ResetPasswordRequest reset = new ResetPasswordRequest();
        reset.setEmail(expired.getEmail());
        reset.setOtp(expired.getOtp());
        reset.setNewPassword("newPassword123");
        assertThrows(RuntimeException.class, () -> authService.resetPassword(reset));
        verify(users, never()).save(any());
    }

    @Test
    void currentOtpCanStillBeVerified() {
        Otp otp = Otp.builder().email("student@example.com").otp("123456").createdAt(new Date()).build();
        when(otps.findByEmail(otp.getEmail())).thenReturn(Optional.of(otp));
        assertEquals("OTP verified successfully", otpService.verifyResetOtp(new VerifyOtpRequest(otp.getEmail(), otp.getOtp())));
        assertTrue(Otp.builder().build().isExpired());
    }

    @Test
    void registrationNormalizesEmailForLoginAndVerification() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("  Student@Example.COM ");
        request.setPassword("password123");
        authService.register(request);
        verify(users).existsByEmail("student@example.com");
        verify(users).save(argThat(user -> "student@example.com".equals(user.getEmail())));
    }

    @Test
    void outsiderCannotUseLegacyHandoverEndpoint() {
        currentUser("attacker");
        handover(ClaimStatus.HANDOVER_PENDING);
        assertThrows(AccessDeniedException.class, () -> claimService.handoverClaim("claim"));
        verify(reports, never()).save(any());
    }

    @Test
    void oneParticipantCannotFinalizeLegacyHandoverAlone() {
        currentUser("finder");
        Claim claim = handover(ClaimStatus.HANDOVER_PENDING);
        when(claims.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        claimService.handoverClaim("claim");
        assertTrue(claim.isFinderConfirmed());
        assertFalse(claim.isOwnerConfirmed());
        assertEquals(ClaimStatus.HANDOVER_PENDING, claim.getStatus());
        verify(reports, never()).save(any());
    }

    @Test
    void cancelledHandoverCannotBeConfirmed() {
        currentUser("finder");
        handover(ClaimStatus.CANCELLED);
        assertThrows(IllegalStateException.class, () -> claimService.confirmPhysicalHandover("claim"));
        verify(claims, never()).save(any());
    }

    @Test
    void onlyFinderCanGenerateCodeSoItIsNotLostInAnOwnerResponse() {
        currentUser("owner");
        handover(ClaimStatus.DISCUSSING);
        assertThrows(IllegalArgumentException.class, () -> claimService.initiateHandover("claim"));
        verify(claims, never()).save(any());
    }

    @Test
    void legacyChatHistoryRejectsNonParticipants() {
        currentUser("attacker");
        MessageRepository messages = mock(MessageRepository.class);
        ChatService service = new ChatService(auth, mock(ConversationRepository.class), messages, reports,
                users, claims, mock(NotificationService.class), mock(SimpMessagingTemplate.class));
        assertThrows(AccessDeniedException.class, () -> service.getConversation("alice", "bob"));
        verifyNoInteractions(messages);
    }
}

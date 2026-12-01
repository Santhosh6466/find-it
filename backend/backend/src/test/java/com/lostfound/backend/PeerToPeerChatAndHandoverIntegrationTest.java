package com.lostfound.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lostfound.backend.dto.*;
import com.lostfound.backend.model.*;
import com.lostfound.backend.model.enums.ClaimStatus;
import com.lostfound.backend.model.enums.ReportStatus;
import com.lostfound.backend.model.enums.ReportType;
import com.lostfound.backend.repository.*;
import com.lostfound.backend.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class PeerToPeerChatAndHandoverIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User studentA; // Lost Owner
    private User studentB; // Finder
    private User studentC; // Third-party unauthorized user

    private String tokenA;
    private String tokenB;
    private String tokenC;

    private Report lostReport;

    @BeforeEach
    void setUp() {
        // Clean test collections
        messageRepository.deleteAll();
        conversationRepository.deleteAll();
        claimRepository.deleteAll();
        reportRepository.deleteAll();
        userRepository.deleteAll();

        // 1. Create Student A (Owner)
        studentA = userRepository.save(User.builder()
                .email("studentA@univ.edu")
                .password(passwordEncoder.encode("Password123!"))
                .fullName("Student A (Owner)")
                .role("STUDENT")
                .isVerified(true)
                .createdAt(new Date())
                .build());
        tokenA = jwtUtil.generateToken(studentA.getEmail());

        // 2. Create Student B (Finder)
        studentB = userRepository.save(User.builder()
                .email("studentB@univ.edu")
                .password(passwordEncoder.encode("Password123!"))
                .fullName("Student B (Finder)")
                .role("STUDENT")
                .isVerified(true)
                .createdAt(new Date())
                .build());
        tokenB = jwtUtil.generateToken(studentB.getEmail());

        // 3. Create Student C (Outsider)
        studentC = userRepository.save(User.builder()
                .email("studentC@univ.edu")
                .password(passwordEncoder.encode("Password123!"))
                .fullName("Student C (Outsider)")
                .role("STUDENT")
                .isVerified(true)
                .createdAt(new Date())
                .build());
        tokenC = jwtUtil.generateToken(studentC.getEmail());

        // 4. Student A reports a LOST wallet
        lostReport = reportRepository.save(Report.builder()
                .title("Black Leather Wallet")
                .description("Lost near Library")
                .privateDescription("Secret: Has student ID #8841 inside")
                .category("Wallets")
                .type(ReportType.LOST)
                .status(ReportStatus.OPEN)
                .reportedBy(studentA.getId())
                .reportDate(new Date())
                .createdAt(new Date())
                .build());
    }

    @Test
    @DisplayName("P2P Workflow: Conversation creation, message exchange, secure code handover, mutual confirmation")
    void testCompletePeerToPeerWorkflow() throws Exception {
        // 1. Student B (Finder) clicks 'Contact Owner' on Student A's lost report
        CreateConversationRequest convRequest = new CreateConversationRequest(lostReport.getId());

        String convResponseStr = mockMvc.perform(post("/chat/conversations")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(convRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId").value(lostReport.getId()))
                .andExpect(jsonPath("$.otherParticipantId").value(studentA.getId()))
                .andReturn().getResponse().getContentAsString();

        ConversationResponse conv = objectMapper.readValue(convResponseStr, ConversationResponse.class);
        String conversationId = conv.getId();
        assertNotNull(conversationId);

        // 2. Student A cannot start a conversation with themselves on their own report
        mockMvc.perform(post("/chat/conversations")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(convRequest)))
                .andExpect(status().is4xxClientError());

        // 3. Student B sends a message: "I found your wallet near the stairs!"
        SendChatMessagePayload sendPayload = SendChatMessagePayload.builder()
                .conversationId(conversationId)
                .message("I found your wallet near the stairs!")
                .build();

        mockMvc.perform(post("/chat/conversations/" + conversationId + "/messages")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sendPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.senderId").value(studentB.getId()))
                .andExpect(jsonPath("$.receiverId").value(studentA.getId()))
                .andExpect(jsonPath("$.message").value("I found your wallet near the stairs!"));

        // 4. Verify message persisted in MongoDB
        List<Message> dbMessages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        assertEquals(1, dbMessages.size());
        assertEquals("I found your wallet near the stairs!", dbMessages.get(0).getMessage());

        // 5. Student A retrieves conversation messages
        mockMvc.perform(get("/chat/conversations/" + conversationId + "/messages")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].senderId").value(studentB.getId()));

        // 6. Student C (Outsider) attempts to read messages - MUST BE FORBIDDEN (403)
        mockMvc.perform(get("/chat/conversations/" + conversationId + "/messages")
                        .header("Authorization", "Bearer " + tokenC))
                .andExpect(status().isForbidden());

        // 7. Student A marks conversation as read
        mockMvc.perform(put("/chat/conversations/" + conversationId + "/read")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        // 8. Initiate Peer-to-Peer Claim
        String claimResponseStr = mockMvc.perform(post("/claims/peer")
                        .param("reportId", lostReport.getId())
                        .param("conversationId", conversationId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISCUSSING"))
                .andReturn().getResponse().getContentAsString();

        Claim claim = objectMapper.readValue(claimResponseStr, Claim.class);
        String claimId = claim.getId();

        // 9. Finder (Student B) initiates Handover -> Generates 6-digit code
        String handoverInitStr = mockMvc.perform(post("/claims/" + claimId + "/handover/initiate")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HANDOVER_PENDING"))
                .andExpect(jsonPath("$.isFinder").value(true))
                .andExpect(jsonPath("$.handoverCode").isString())
                .andReturn().getResponse().getContentAsString();

        HandoverStatusResponse finderHandover = objectMapper.readValue(handoverInitStr, HandoverStatusResponse.class);
        String rawCode = finderHandover.getHandoverCode();
        assertNotNull(rawCode);
        assertEquals(6, rawCode.length());

        // Verify raw code is NOT stored plain text in MongoDB (only hash is stored)
        Claim dbClaim = claimRepository.findById(claimId).orElseThrow();
        assertNotEquals(rawCode, dbClaim.getHandoverCodeHash());
        assertNotNull(dbClaim.getHandoverCodeHash());

        // 10. Owner (Student A) checks handover status -> handoverCode MUST BE NULL
        mockMvc.perform(get("/claims/" + claimId + "/handover")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.handoverCode").doesNotExist())
                .andExpect(jsonPath("$.isOwner").value(true));

        // 11. Owner enters INCORRECT code -> Rejection with attempts decrement
        VerifyHandoverRequest wrongCodeRequest = new VerifyHandoverRequest("000000");
        mockMvc.perform(post("/claims/" + claimId + "/handover/verify")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrongCodeRequest)))
                .andExpect(status().is4xxClientError());

        // 12. Owner enters CORRECT code -> Verification succeeds
        VerifyHandoverRequest correctCodeRequest = new VerifyHandoverRequest(rawCode);
        mockMvc.perform(post("/claims/" + claimId + "/handover/verify")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(correctCodeRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownerConfirmed").value(true));

        // At this point, Finder has not confirmed yet, so report is still not RETURNED
        Report midReport = reportRepository.findById(lostReport.getId()).orElseThrow();
        assertNotEquals(ReportStatus.RETURNED, midReport.getStatus());

        // 13. Finder confirms physical exchange
        mockMvc.perform(post("/claims/" + claimId + "/handover/confirm")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finderConfirmed").value(true))
                .andExpect(jsonPath("$.status").value("HANDED_OVER"))
                .andExpect(jsonPath("$.completed").value(true));

        // 14. Report status MUST now atomically be RETURNED!
        Report finalReport = reportRepository.findById(lostReport.getId()).orElseThrow();
        assertEquals(ReportStatus.RETURNED, finalReport.getStatus());

        Claim finalClaim = claimRepository.findById(claimId).orElseThrow();
        assertEquals(ClaimStatus.HANDED_OVER, finalClaim.getStatus());
        assertTrue(finalClaim.isOwnerConfirmed());
        assertTrue(finalClaim.isFinderConfirmed());
    }

    @Test
    @DisplayName("Private description must never be exposed to unauthorized users")
    void testPrivateDescriptionMasking() throws Exception {
        // Student A (Owner) can see their own private description
        mockMvc.perform(get("/reports/" + lostReport.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.privateDescription").value("Secret: Has student ID #8841 inside"));

        // Student C (Unrelated user) CANNOT see private description
        mockMvc.perform(get("/reports/" + lostReport.getId())
                        .header("Authorization", "Bearer " + tokenC))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.privateDescription").doesNotExist());
    }
}


package com.lostfound.backend.config;

import com.lostfound.backend.model.User;
import com.lostfound.backend.repository.UserRepository;
import com.lostfound.backend.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader == null) {
                authHeader = accessor.getFirstNativeHeader("token");
            }
            if (authHeader == null) {
                authHeader = accessor.getFirstNativeHeader("passcode");
            }

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                authHeader = authHeader.substring(7);
            }

            if (authHeader == null || authHeader.trim().isEmpty()) {
                log.warn("STOMP connection rejected: Missing JWT Authorization header");
                throw new AccessDeniedException("Authentication required: Missing JWT token");
            }

            try {
                String email = jwtUtil.extractEmail(authHeader.trim());
                if (email == null) {
                    throw new AccessDeniedException("Invalid JWT token: subject is missing");
                }

                User user = userRepository.findByEmail(email).orElse(null);
                if (user == null) {
                    log.warn("STOMP connection rejected: User not found for email: {}", email);
                    throw new AccessDeniedException("User not found for token");
                }

                // Create a Principal identified by userId so convertAndSendToUser(userId, ...) matches
                Principal userPrincipal = new UsernamePasswordAuthenticationToken(
                        user.getId(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
                );

                accessor.setUser(userPrincipal);

                if (accessor.getSessionAttributes() != null) {
                    accessor.getSessionAttributes().put("userId", user.getId());
                    accessor.getSessionAttributes().put("email", user.getEmail());
                    accessor.getSessionAttributes().put("fullName", user.getFullName());
                }

                log.info("STOMP client connected successfully: userId={}, email={}", user.getId(), user.getEmail());
            } catch (Exception ex) {
                log.error("STOMP JWT authentication failure: {}", ex.getMessage());
                throw new AccessDeniedException("STOMP authentication failed: " + ex.getMessage());
            }
        }

        return message;
    }
}


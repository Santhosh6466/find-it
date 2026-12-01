package com.lostfound.backend.model;

import lombok.*;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

@Document(collection = "otps")

public class Otp {

    private static final long VALIDITY_MS = 10 * 60 * 1000L;

    public boolean isExpired() {
        long age = createdAt == null ? Long.MAX_VALUE : System.currentTimeMillis() - createdAt.getTime();
        return age < 0 || age >= VALIDITY_MS;
    }

    @Id
    private String id;

    private String email;

    private String otp;

    private Date createdAt;
}

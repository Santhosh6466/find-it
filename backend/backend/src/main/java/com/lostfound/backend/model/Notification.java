package com.lostfound.backend.model;

import lombok.*;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

@Document(collection = "notifications")

public class Notification {

    @Id
    private String id;

    private String userId;

    private String title;

    private String message;

    // NEW FIELD
    private String relatedUserId;

    // OPTIONAL
    private String relatedReportId;

    private Boolean isRead;

    private Date createdAt;
}
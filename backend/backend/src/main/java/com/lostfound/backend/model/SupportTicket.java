package com.lostfound.backend.model;

import com.lostfound.backend.model.enums.SupportStatus;

import lombok.*;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

@Document(collection = "supportTickets")

public class SupportTicket {

    @Id
    private String id;

    private String userId;

    private String category;

    private String title;

    private String description;

    private List<String> images;

    private SupportStatus status;

    private Date createdAt;
}
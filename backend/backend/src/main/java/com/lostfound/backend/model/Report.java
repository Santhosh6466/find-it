package com.lostfound.backend.model;

import com.lostfound.backend.model.enums.ReportStatus;
import com.lostfound.backend.model.enums.ReportType;

import lombok.*;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

@Document(collection = "reports")

public class Report {

    @Id
    private String id;

    private String title;

    private String description;

    private String privateDescription;

    private String category;

    private ReportType type;

    private ReportStatus status;

    private List<String> imageUrls;

    private Date reportDate;

    private Location location;

    private Boolean hideContact;

    private String reportedBy;

    private List<String> possibleMatches;

    private Date createdAt;
}
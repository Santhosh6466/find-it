package com.lostfound.backend.dto;

import com.lostfound.backend.model.Location;
import com.lostfound.backend.model.enums.ReportType;

import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class CreateReportRequest {

    private String title;

    private String description;

    private String privateDescription;

    private String category;

    private ReportType type;

    private List<String> imageUrls;

    private Date reportDate;

    private Location location;

    private Boolean hideContact;
}
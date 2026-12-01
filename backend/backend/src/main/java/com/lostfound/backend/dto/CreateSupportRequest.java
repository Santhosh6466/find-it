package com.lostfound.backend.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreateSupportRequest {

    private String userId;

    private String category;

    private String title;

    private String description;

    private List<String> images;
}
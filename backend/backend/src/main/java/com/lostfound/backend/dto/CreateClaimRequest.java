package com.lostfound.backend.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreateClaimRequest {


    private String reportId;

    private String proofText;

    private List<String> proofImages;
}
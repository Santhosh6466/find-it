package com.lostfound.backend.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {

    private String fullName;

    private String phone;

    private String profileImage;

    private String location;
}
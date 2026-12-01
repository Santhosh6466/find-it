package com.lostfound.backend.controller;

import com.lostfound.backend.dto.ChangePasswordRequest;
import com.lostfound.backend.dto.UpdateProfileRequest;
import com.lostfound.backend.model.User;
import com.lostfound.backend.service.ProfileService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor

public class ProfileController {

    private final ProfileService profileService;

    @GetMapping("/{userId}")
    public User getProfile(
            @PathVariable String userId
    ) {

        return profileService.getProfile(userId);
    }

    @PutMapping("/{userId}")
    public User updateProfile(

            @PathVariable String userId,

            @RequestBody
            UpdateProfileRequest request
    ) {

        return profileService.updateProfile(
                userId,
                request
        );
    }

    @PutMapping("/change-password")
    public String changePassword(
            @RequestBody
            ChangePasswordRequest request
    ) {

        return profileService.changePassword(
                request
        );
    }

    @DeleteMapping("/{userId}")
    public String deleteAccount(
            @PathVariable String userId
    ) {

        return profileService.deleteAccount(
                userId
        );
    }
}
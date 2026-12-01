package com.lostfound.backend.controller;

import com.lostfound.backend.dto.SendOtpRequest;
import com.lostfound.backend.dto.VerifyOtpRequest;
import com.lostfound.backend.service.OtpService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/otp")
@RequiredArgsConstructor

public class OtpController {

    private final OtpService otpService;

    @PostMapping("/send")
    public String sendOtp(
            @RequestBody SendOtpRequest request
    ) {

        return otpService.sendOtp(
                request.getEmail()
        );
    }

    @PostMapping("/verify")
    public String verifyOtp(
            @RequestBody VerifyOtpRequest request
    ) {

        return otpService.verifyOtp(request);
    }
}
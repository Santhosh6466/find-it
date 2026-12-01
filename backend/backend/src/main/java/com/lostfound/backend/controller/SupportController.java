package com.lostfound.backend.controller;

import com.lostfound.backend.dto.CreateSupportRequest;
import com.lostfound.backend.model.SupportTicket;
import com.lostfound.backend.service.SupportService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/support")
@RequiredArgsConstructor

public class SupportController {

    private final SupportService supportService;

    @PostMapping
    public SupportTicket createTicket(
            @RequestBody CreateSupportRequest request
    ) {

        return supportService.createTicket(request);
    }

    @GetMapping("/{userId}")
    public List<SupportTicket> getUserTickets(
            @PathVariable String userId
    ) {

        return supportService.getUserTickets(userId);
    }
}
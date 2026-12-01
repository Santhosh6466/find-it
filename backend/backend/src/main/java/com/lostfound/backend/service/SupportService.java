package com.lostfound.backend.service;

import com.lostfound.backend.dto.CreateSupportRequest;
import com.lostfound.backend.model.SupportTicket;
import com.lostfound.backend.model.enums.SupportStatus;
import com.lostfound.backend.repository.SupportRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor

public class SupportService {

    private final SupportRepository supportRepository;

    public SupportTicket createTicket(
            CreateSupportRequest request
    ) {

        SupportTicket ticket =
                SupportTicket.builder()

                        .userId(request.getUserId())

                        .category(request.getCategory())

                        .title(request.getTitle())

                        .description(request.getDescription())

                        .images(request.getImages())

                        .status(SupportStatus.PENDING)

                        .createdAt(new Date())

                        .build();

        return supportRepository.save(ticket);
    }

    public List<SupportTicket> getUserTickets(
            String userId
    ) {

        return supportRepository.findByUserId(userId);
    }
}
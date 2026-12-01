package com.lostfound.backend.repository;

import com.lostfound.backend.model.SupportTicket;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface SupportRepository
        extends MongoRepository<SupportTicket, String> {

    List<SupportTicket> findByUserId(String userId);
}
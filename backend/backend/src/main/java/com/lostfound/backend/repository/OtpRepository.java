package com.lostfound.backend.repository;

import com.lostfound.backend.model.Otp;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface OtpRepository
        extends MongoRepository<Otp, String> {

    Optional<Otp> findByEmail(String email);
}
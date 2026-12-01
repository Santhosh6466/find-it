package com.lostfound.backend.repository;

import com.lostfound.backend.model.Report;
import com.lostfound.backend.model.enums.ReportType;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReportRepository
        extends MongoRepository<Report, String> {

    List<Report> findByType(ReportType type);

    List<Report> findByCategory(String category);
}
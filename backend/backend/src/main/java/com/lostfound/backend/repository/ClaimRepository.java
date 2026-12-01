package com.lostfound.backend.repository;

import com.lostfound.backend.model.Claim;
import com.lostfound.backend.model.enums.ClaimStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClaimRepository extends MongoRepository<Claim, String> {

    List<Claim> findByOwnerId(String ownerId);

    List<Claim> findByFounderId(String founderId);

    List<Claim> findByReportId(String reportId);

    Optional<Claim> findByConversationId(String conversationId);

    List<Claim> findByReportIdAndStatusIn(String reportId, Collection<ClaimStatus> statuses);

    Optional<Claim> findFirstByReportIdAndStatusInOrderByCreatedAtDesc(String reportId, Collection<ClaimStatus> statuses);

    List<Claim> findByOwnerIdOrFounderIdOrderByCreatedAtDesc(String ownerId, String founderId);
}

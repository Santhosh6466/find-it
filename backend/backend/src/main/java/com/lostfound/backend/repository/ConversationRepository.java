package com.lostfound.backend.repository;

import com.lostfound.backend.model.Conversation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends MongoRepository<Conversation, String> {

    @Query("{ 'reportId': ?0, 'participantIds': { $all: [?1, ?2] } }")
    Optional<Conversation> findByReportIdAndParticipants(String reportId, String user1, String user2);

    List<Conversation> findByParticipantIdsContainingOrderByLastMessageAtDesc(String userId);

    List<Conversation> findByParticipantIdsContainingOrderByCreatedAtDesc(String userId);

    List<Conversation> findByReportId(String reportId);
}


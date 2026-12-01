package com.lostfound.backend.repository;

import com.lostfound.backend.model.Message;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {

    List<Message> findByConversationIdOrderByCreatedAtAsc(String conversationId);

    List<Message> findByConversationIdAndReceiverIdAndIsReadFalse(String conversationId, String receiverId);

    long countByConversationIdAndReceiverIdAndIsReadFalse(String conversationId, String receiverId);

    // Legacy queries preserved for backward compatibility
    List<Message> findBySenderIdAndReceiverId(String senderId, String receiverId);

    List<Message> findByReceiverIdAndSenderId(String receiverId, String senderId);
}

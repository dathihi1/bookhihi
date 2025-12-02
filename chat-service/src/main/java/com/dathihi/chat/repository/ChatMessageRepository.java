package com.dathihi.chat.repository;

import com.dathihi.chat.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChatMessageRepository extends MongoRepository<ChatMessage, String> {
    List<ChatMessage> findByConversationIdOrderByTimestampDesc(String conversationId);

    Page<ChatMessage> findByConversationIdOrderByTimestampDesc(String conversationId, Pageable pageable);

    @Query("{ 'content': { $regex: ?0, $options: 'i' } }")
    Page<ChatMessage> searchByContent(String searchTerm, Pageable pageable);

    @Query("{ 'conversationId': ?0, 'senderId': ?1 }")
    Page<ChatMessage> findByConversationIdAndSenderId(String conversationId, String senderId, Pageable pageable);

    List<String> findDistinctConversationIdBySenderId(String senderId);
}

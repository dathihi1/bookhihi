package com.dathihi.chat.service;

import com.dathihi.chat.dto.response.ChatMessageResponse;
import com.dathihi.chat.dto.response.ConversationResponse;
import com.dathihi.chat.entity.ChatMessage;
import com.dathihi.chat.mapper.ChatMessageMapper;
import com.dathihi.chat.repository.ChatMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ChatMessageMapper chatMessageMapper;

    public ChatMessage saveMessage(ChatMessage message) {
        return chatMessageRepository.save(message);
    }

    public void sendToKafka(ChatMessage message) {
        try {
            kafkaTemplate.send("chat.messages", message);
        } catch (Exception e) {
            log.error("Error sending message to Kafka", e);
        }
    }

    // REST API methods
    public Page<ChatMessageResponse> getMessageHistory(String conversationId, Pageable pageable) {
        log.info("Getting message history for conversation: {}", conversationId);
        return chatMessageRepository.findByConversationIdOrderByTimestampDesc(conversationId, pageable)
                .map(chatMessageMapper::toChatMessageResponse);
    }

    public Page<ChatMessageResponse> searchMessages(String searchTerm, Pageable pageable) {
        log.info("Searching messages with term: {}", searchTerm);
        return chatMessageRepository.searchByContent(searchTerm, pageable)
                .map(chatMessageMapper::toChatMessageResponse);
    }

    public List<ConversationResponse> getUserConversations(String userId) {
        log.info("Getting conversations for user: {}", userId);
        List<String> conversationIds = chatMessageRepository.findDistinctConversationIdBySenderId(userId);

        return conversationIds.stream()
                .map(convId -> {
                    List<ChatMessage> messages = chatMessageRepository
                            .findByConversationIdOrderByTimestampDesc(convId);
                    ChatMessage lastMessage = messages.isEmpty() ? null : messages.get(0);

                    return ConversationResponse.builder()
                            .conversationId(convId)
                            .lastMessage(
                                    lastMessage != null ? chatMessageMapper.toChatMessageResponse(lastMessage) : null)
                            .unreadCount(0L) // TODO: Implement unread count logic
                            .build();
                })
                .collect(Collectors.toList());
    }
}

package com.dathihi.chat.controller;

import com.dathihi.chat.dto.response.ApiResponse;
import com.dathihi.chat.dto.response.ChatMessageResponse;
import com.dathihi.chat.dto.response.ConversationResponse;
import com.dathihi.chat.entity.ChatMessage;
import com.dathihi.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RestController
@RequestMapping("/messages")
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final SimpMessagingTemplate messagingTemplate;
    private final ChatService chatService;

    // ========== WebSocket Handlers ==========

    // Handle messages sent to /app/chat/movie/{movieId}
    @MessageMapping("/chat/movie/{movieId}")
    public void sendMessage(@DestinationVariable String movieId, @Payload ChatMessage chatMessage) {
        log.info("Received message for movie {}: {}", movieId, chatMessage.getContent());

        chatMessage.setTimestamp(LocalDateTime.now());
        chatMessage.setConversationId("movie:" + movieId);

        // Save to MongoDB
        ChatMessage savedMessage = chatService.saveMessage(chatMessage);

        // Broadcast to all subscribers of /topic/movie/{movieId}
        messagingTemplate.convertAndSend("/topic/movie/" + movieId, savedMessage);

        // Also send to Kafka for other services (notifications, etc.)
        chatService.sendToKafka(savedMessage);
    }

    // Handle typing indicators
    @MessageMapping("/chat/movie/{movieId}/typing")
    public void typing(@DestinationVariable String movieId, @Payload ChatMessage chatMessage) {
        // Just broadcast, don't save
        messagingTemplate.convertAndSend("/topic/movie/" + movieId, chatMessage);
    }

    // ========== REST API Endpoints ==========

    /**
     * Get message history for a conversation with pagination
     */
    @GetMapping
    public ApiResponse<Page<ChatMessageResponse>> getMessageHistory(
            @RequestParam String conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("REST: Get message history for conversation: {}", conversationId);

        Pageable pageable = PageRequest.of(page, size);
        Page<ChatMessageResponse> messages = chatService.getMessageHistory(conversationId, pageable);

        return ApiResponse.<Page<ChatMessageResponse>>builder()
                .message("Messages retrieved successfully")
                .result(messages)
                .build();
    }

    /**
     * Search messages by content
     */
    @GetMapping("/search")
    public ApiResponse<Page<ChatMessageResponse>> searchMessages(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("REST: Search messages with query: {}", q);

        Pageable pageable = PageRequest.of(page, size);
        Page<ChatMessageResponse> messages = chatService.searchMessages(q, pageable);

        return ApiResponse.<Page<ChatMessageResponse>>builder()
                .message("Search completed successfully")
                .result(messages)
                .build();
    }

    /**
     * Get all conversations for the authenticated user
     */
    @GetMapping("/conversations")
    public ApiResponse<List<ConversationResponse>> getUserConversations(
            @AuthenticationPrincipal Jwt jwt) {
        String userId = jwt.getSubject();
        log.info("REST: Get conversations for user: {}", userId);

        List<ConversationResponse> conversations = chatService.getUserConversations(userId);

        return ApiResponse.<List<ConversationResponse>>builder()
                .message("Conversations retrieved successfully")
                .result(conversations)
                .build();
    }
}

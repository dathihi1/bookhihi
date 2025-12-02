package com.dathihi.chat.dto.response;

import com.dathihi.chat.entity.ChatMessage;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageResponse {
    private String id;
    private String conversationId;
    private String senderId;
    private String senderName;
    private String content;
    private ChatMessage.MessageType type;
    private LocalDateTime timestamp;
}

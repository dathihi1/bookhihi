package com.dathihi.chat.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConversationResponse {
    private String conversationId;
    private ChatMessageResponse lastMessage;
    private Long unreadCount;
}

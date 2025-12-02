package com.dathihi.chat.mapper;

import com.dathihi.chat.dto.response.ChatMessageResponse;
import com.dathihi.chat.entity.ChatMessage;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2025-12-02T09:52:16+0700",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.44.0.v20251118-1623, environment: Java 21.0.9 (Eclipse Adoptium)"
)
@Component
public class ChatMessageMapperImpl implements ChatMessageMapper {

    @Override
    public ChatMessageResponse toChatMessageResponse(ChatMessage chatMessage) {
        if ( chatMessage == null ) {
            return null;
        }

        ChatMessageResponse.ChatMessageResponseBuilder chatMessageResponse = ChatMessageResponse.builder();

        chatMessageResponse.content( chatMessage.getContent() );
        chatMessageResponse.conversationId( chatMessage.getConversationId() );
        chatMessageResponse.id( chatMessage.getId() );
        chatMessageResponse.senderId( chatMessage.getSenderId() );
        chatMessageResponse.senderName( chatMessage.getSenderName() );
        chatMessageResponse.timestamp( chatMessage.getTimestamp() );
        chatMessageResponse.type( chatMessage.getType() );

        return chatMessageResponse.build();
    }
}

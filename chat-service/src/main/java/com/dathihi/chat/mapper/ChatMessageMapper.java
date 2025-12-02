package com.dathihi.chat.mapper;

import com.dathihi.chat.dto.response.ChatMessageResponse;
import com.dathihi.chat.entity.ChatMessage;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ChatMessageMapper {
    ChatMessageResponse toChatMessageResponse(ChatMessage chatMessage);
}

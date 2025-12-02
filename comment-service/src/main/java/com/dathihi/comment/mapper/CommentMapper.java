package com.dathihi.comment.mapper;

import com.dathihi.comment.dto.request.CommentRequest;
import com.dathihi.comment.dto.response.CommentResponse;
import com.dathihi.comment.entity.Comment;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface CommentMapper {

    CommentResponse toCommentResponse(Comment comment);

    Comment toComment(CommentRequest request);

    void updateCommentFromRequest(CommentRequest request, @MappingTarget Comment comment);
}

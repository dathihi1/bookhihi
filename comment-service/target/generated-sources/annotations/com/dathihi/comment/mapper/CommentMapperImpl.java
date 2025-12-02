package com.dathihi.comment.mapper;

import com.dathihi.comment.dto.request.CommentRequest;
import com.dathihi.comment.dto.response.CommentResponse;
import com.dathihi.comment.entity.Comment;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.44.0.v20251118-1623, environment: Java 21.0.9 (Eclipse Adoptium)"
)
@Component
public class CommentMapperImpl implements CommentMapper {

    @Override
    public CommentResponse toCommentResponse(Comment comment) {
        if ( comment == null ) {
            return null;
        }

        CommentResponse.CommentResponseBuilder commentResponse = CommentResponse.builder();

        commentResponse.bookId( comment.getBookId() );
        commentResponse.chapterId( comment.getChapterId() );
        commentResponse.content( comment.getContent() );
        commentResponse.createdAt( comment.getCreatedAt() );
        commentResponse.id( comment.getId() );
        if ( comment.getLikeCount() != null ) {
            commentResponse.likeCount( comment.getLikeCount().longValue() );
        }
        commentResponse.parentCommentId( comment.getParentCommentId() );
        commentResponse.status( comment.getStatus() );
        commentResponse.updatedAt( comment.getUpdatedAt() );
        commentResponse.userId( comment.getUserId() );

        return commentResponse.build();
    }

    @Override
    public Comment toComment(CommentRequest request) {
        if ( request == null ) {
            return null;
        }

        Comment.CommentBuilder comment = Comment.builder();

        comment.bookId( request.getBookId() );
        comment.chapterId( request.getChapterId() );
        comment.content( request.getContent() );
        comment.parentCommentId( request.getParentCommentId() );

        return comment.build();
    }

    @Override
    public void updateCommentFromRequest(CommentRequest request, Comment comment) {
        if ( request == null ) {
            return;
        }

        if ( request.getBookId() != null ) {
            comment.setBookId( request.getBookId() );
        }
        if ( request.getChapterId() != null ) {
            comment.setChapterId( request.getChapterId() );
        }
        if ( request.getContent() != null ) {
            comment.setContent( request.getContent() );
        }
        if ( request.getParentCommentId() != null ) {
            comment.setParentCommentId( request.getParentCommentId() );
        }
    }
}

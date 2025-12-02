package com.dathihi.comment.service;

import com.dathihi.comment.dto.request.CommentRequest;
import com.dathihi.comment.dto.request.CommentUpdateRequest;
import com.dathihi.comment.dto.response.CommentResponse;
import com.dathihi.comment.dto.response.CommentStatsResponse;
import com.dathihi.comment.entity.Comment;
import com.dathihi.comment.entity.Comment.CommentStatus;
import com.dathihi.comment.exception.AppException;
import com.dathihi.comment.exception.ErrorCode;
import com.dathihi.comment.mapper.CommentMapper;
import com.dathihi.comment.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommentService {

    private final CommentRepository commentRepository;
    private final CommentMapper commentMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    public CommentResponse createComment(CommentRequest request, String userId) {
        log.info("Creating comment for book {} by user {}", request.getBookId(), userId);

        Comment comment = commentMapper.toComment(request);
        comment.setUserId(userId);
        comment.setBookId(request.getBookId());
        comment.setChapterId(request.getChapterId());
        comment.setStatus(CommentStatus.ACTIVE);
        comment.onCreate();

        Comment savedComment = commentRepository.save(comment);

        // Publish Kafka event
        publishCommentEvent("comment.created", savedComment);

        return commentMapper.toCommentResponse(savedComment);
    }

    public Page<CommentResponse> getCommentsByBook(Long bookId, Pageable pageable) {
        log.info("Getting comments for book {}", bookId);
        return commentRepository.findByBookIdAndStatus(bookId, CommentStatus.ACTIVE, pageable)
                .map(commentMapper::toCommentResponse);
    }

    public Page<CommentResponse> getCommentsByChapter(String chapterId, Pageable pageable) {
        log.info("Getting comments for chapter {}", chapterId);
        return commentRepository.findByChapterIdAndStatus(chapterId, CommentStatus.ACTIVE, pageable)
                .map(commentMapper::toCommentResponse);
    }

    public CommentResponse getCommentById(String id) {
        log.info("Getting comment {}", id);
        Comment comment = commentRepository.findById(id)
                .filter(c -> c.getStatus() == CommentStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));
        return commentMapper.toCommentResponse(comment);
    }

    public Page<CommentResponse> getMyComments(String userId, Pageable pageable) {
        log.info("Getting comments for user {}", userId);
        return commentRepository.findByUserIdAndStatus(userId, CommentStatus.ACTIVE, pageable)
                .map(commentMapper::toCommentResponse);
    }

    @Transactional
    public CommentResponse updateComment(String id, CommentUpdateRequest request, String userId) {
        log.info("Updating comment {} by user {}", id, userId);

        Comment comment = commentRepository.findById(id)
                .filter(c -> c.getStatus() == CommentStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        // Check authorization
        if (!comment.getUserId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        // Update fields
        if (request.getContent() != null) {
            comment.setContent(request.getContent());
        }
        comment.onUpdate();

        Comment updatedComment = commentRepository.save(comment);

        // Publish Kafka event
        publishCommentEvent("comment.updated", updatedComment);

        return commentMapper.toCommentResponse(updatedComment);
    }

    @Transactional
    public void deleteComment(String id, String userId) {
        log.info("Deleting comment {} by user {}", id, userId);

        Comment comment = commentRepository.findById(id)
                .filter(c -> c.getStatus() == CommentStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        // Check authorization
        if (!comment.getUserId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        comment.setStatus(CommentStatus.DELETED);
        commentRepository.save(comment);

        // Publish Kafka event
        publishCommentEvent("comment.deleted", comment);
    }

    @Transactional
    public CommentResponse likeComment(String id) {
        Comment comment = commentRepository.findById(id)
                .filter(c -> c.getStatus() == CommentStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));
        
        comment.setLikeCount(comment.getLikeCount() + 1);
        return commentMapper.toCommentResponse(commentRepository.save(comment));
    }

    public CommentStatsResponse getCommentStats(Long bookId) {
        log.info("Getting comment stats for book {}", bookId);

        Long totalComments = commentRepository.countByBookIdAndStatus(bookId, CommentStatus.ACTIVE);

        return CommentStatsResponse.builder()
                .totalComments(totalComments)
                .averageRating(0.0) // No rating in comments currently
                .build();
    }

    private void publishCommentEvent(String topic, Comment comment) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("commentId", comment.getId());
            event.put("bookId", comment.getBookId());
            event.put("userId", comment.getUserId());
            event.put("content", comment.getContent());
            event.put("action", topic.substring(topic.lastIndexOf('.') + 1).toUpperCase());
            event.put("timestamp", comment.getUpdatedAt());

            kafkaTemplate.send(topic, event);
            log.info("Published comment event to topic: {}", topic);
        } catch (Exception e) {
            log.error("Error publishing comment event to Kafka", e);
        }
    }
}

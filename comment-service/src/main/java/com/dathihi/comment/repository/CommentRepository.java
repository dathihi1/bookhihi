package com.dathihi.comment.repository;

import com.dathihi.comment.entity.Comment;
import com.dathihi.comment.entity.Comment.CommentStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentRepository extends MongoRepository<Comment, String> {

    Page<Comment> findByBookIdAndStatus(Long bookId, CommentStatus status, Pageable pageable);

    Page<Comment> findByChapterIdAndStatus(String chapterId, CommentStatus status, Pageable pageable);

    Page<Comment> findByUserIdAndStatus(String userId, CommentStatus status, Pageable pageable);

    Long countByBookIdAndStatus(Long bookId, CommentStatus status);

    Long countByChapterIdAndStatus(String chapterId, CommentStatus status);

    Optional<Comment> findByIdAndStatus(String id, CommentStatus status);

    List<Comment> findByParentCommentIdAndStatus(String parentCommentId, CommentStatus status);
}

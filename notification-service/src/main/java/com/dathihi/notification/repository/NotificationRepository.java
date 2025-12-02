package com.dathihi.notification.repository;

import com.dathihi.notification.entity.Notification;
import com.dathihi.notification.entity.Notification.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends MongoRepository<Notification, String> {

    // ================= BASIC QUERIES =================

    Page<Notification> findByUserIdOrderByTimestampDesc(String userId, Pageable pageable);

    Long countByUserIdAndIsRead(String userId, boolean isRead);

    Page<Notification> findByUserIdAndIsReadOrderByTimestampDesc(String userId, boolean isRead, Pageable pageable);

    // ================= TYPE-BASED QUERIES =================

    Page<Notification> findByUserIdAndTypeOrderByTimestampDesc(String userId, NotificationType type, Pageable pageable);

    Long countByUserIdAndType(String userId, NotificationType type);

    Long countByUserIdAndTypeAndIsRead(String userId, NotificationType type, boolean isRead);

    List<Notification> findByUserIdAndType(String userId, NotificationType type);

    // ================= TIMESTAMP-BASED QUERIES =================

    @Query("{ 'userId': ?0, 'timestamp': { $lt: ?1 } }")
    List<Notification> findByTimestampBefore(String userId, LocalDateTime timestamp);

    @Query("{ 'userId': ?0, 'timestamp': { $gt: ?1 } }")
    List<Notification> findByTimestampAfter(String userId, LocalDateTime timestamp);

    @Query("{ 'userId': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<Notification> findByTimestampBetween(String userId, LocalDateTime start, LocalDateTime end);

    // ================= SEARCH QUERIES =================

    @Query("{ 'userId': ?0, '$or': [ { 'title': { $regex: ?1, $options: 'i' } }, { 'message': { $regex: ?1, $options: 'i' } } ] }")
    Page<Notification> findByUserIdAndMessageContainingIgnoreCaseOrderByTimestampDesc(String userId, String query, Pageable pageable);

    @Query("{ 'userId': ?0, 'title': { $regex: ?1, $options: 'i' } }")
    Page<Notification> findByUserIdAndTitleContainingIgnoreCaseOrderByTimestampDesc(String userId, String title, Pageable pageable);

    // ================= BATCH OPERATIONS =================

    @Query(value = "{ 'userId': ?0, 'isRead': ?1 }", delete = true)
    void deleteByUserIdAndIsRead(String userId, boolean isRead);

    @Query(value = "{ 'userId': ?0, 'type': ?1, 'isRead': ?2 }", delete = true)
    void deleteByUserIdAndTypeAndIsRead(String userId, NotificationType type, boolean isRead);

    @Query(value = "{ 'userId': ?0, 'timestamp': { $lt: ?1 } }", delete = true)
    void deleteByUserIdAndTimestampBefore(String userId, LocalDateTime timestamp);

    // ================= COUNT QUERIES =================

    @Query("{ 'userId': ?0, 'timestamp': { $gt: ?1 } }")
    Long countByUserIdAndTimestampAfter(String userId, LocalDateTime timestamp);

    @Query("{ 'userId': ?0, 'type': { $in: ?1 } }")
    Long countByUserIdAndTypeIn(String userId, List<NotificationType> types);

    // ================= CLEANUP QUERIES =================

    @Query(value = "{ 'timestamp': { $lt: ?0 } }")
    void deleteByTimestampBefore(LocalDateTime timestamp);

    // ================= PERFORMANCE QUERIES =================

    @Query(value = "{ 'userId': ?0, 'isRead': false }", fields = "{ 'id': 1, 'userId': 1, 'type': 1, 'title': 1, 'message': 1, 'timestamp': 1 }")
    List<Notification> findUnreadNotificationsBasic(String userId);

    List<Notification> findTop10ByUserIdOrderByTimestampDesc(String userId);

    List<Notification> findTop5ByUserIdAndIsReadOrderByTimestampDesc(String userId);

    // ================= METADATA QUERIES =================

    @Query("{ 'userId': ?0, 'metadata.bookId': ?1 }")
    List<Notification> findByUserIdAndBookId(String userId, String bookId);

    @Query("{ 'userId': ?0, 'metadata.movieId': ?1 }")
    List<Notification> findByUserIdAndMovieId(String userId, String movieId);

    @Query("{ 'userId': ?0, 'metadata.actionUrl': { $regex: ?1, $options: 'i' } }")
    List<Notification> findByUserIdAndActionUrlContainingIgnoreCase(String userId, String actionUrl);
}

package com.dathihi.post.repository;

import com.dathihi.post.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findByBookId(Long bookId);

    List<Post> findByUserId(String userId);
}

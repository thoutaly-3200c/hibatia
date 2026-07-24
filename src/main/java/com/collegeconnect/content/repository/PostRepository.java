package com.collegeconnect.content.repository;
import com.collegeconnect.content.entity.Post;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.UUID;

@Repository
public interface PostRepository extends JpaRepository<Post, UUID> {
    Page<Post> findByCommunityIdAndIsDeletedFalseOrderByCreatedAtDesc(UUID communityId, Pageable p);
    Page<Post> findByAuthorIdAndIsDeletedFalseOrderByCreatedAtDesc(UUID authorId, Pageable p);
    Page<Post> findByContextTypeAndContextIdAndIsDeletedFalse(Post.ContextType type, UUID contextId, Pageable p);
    @Modifying @Query("UPDATE Post p SET p.likeCount = p.likeCount + :d WHERE p.id = :id") void updateLikes(UUID id, long d);
    @Modifying @Query("UPDATE Post p SET p.commentCount = p.commentCount + :d WHERE p.id = :id") void updateComments(UUID id, long d);
    @Modifying @Query("UPDATE Post p SET p.viewCount = p.viewCount + 1 WHERE p.id = :id") void incrementViews(UUID id);
}

package com.collegeconnect.content.repository;
import com.collegeconnect.content.entity.Article;
import com.collegeconnect.content.entity.Post;
import org.springframework.data.domain.*; import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository; import java.util.UUID;

@Repository
public interface ArticleRepository extends JpaRepository<Article, UUID> {
    Page<Article> findByCommunityIdAndStatusOrderByPublishedAtDesc(UUID communityId, Article.ArticleStatus status, Pageable p);
    Page<Article> findByAuthorIdAndStatusOrderByPublishedAtDesc(UUID authorId, Article.ArticleStatus status, Pageable p);
    Page<Article> findByContextTypeAndContextIdAndStatus(Post.ContextType type, UUID contextId, Article.ArticleStatus status, Pageable p);
    @Query("SELECT a FROM Article a WHERE a.status='PUBLISHED' AND (LOWER(a.title) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(a.body) LIKE LOWER(CONCAT('%',:q,'%')))") Page<Article> search(String q, Pageable p);
    @Modifying @Query("UPDATE Article a SET a.viewCount = a.viewCount + 1 WHERE a.id = :id") void incrementViews(UUID id);
}

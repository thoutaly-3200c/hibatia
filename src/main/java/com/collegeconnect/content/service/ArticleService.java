package com.collegeconnect.content.service;

import com.collegeconnect.content.entity.Article;
import com.collegeconnect.content.entity.Post;
import com.collegeconnect.content.repository.ArticleRepository;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class ArticleService {

    private final ArticleRepository articleRepo;
    private final UserRepository    userRepo;

    @Transactional
    public Article create(UUID authorId, String title, String body, String coverImageUrl,
                          UUID communityId, Post.ContextType contextType, UUID contextId,
                          Set<String> tags, boolean publish) {
        User author = userRepo.findActiveById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Article article = Article.builder()
                .author(author).title(title).body(body).coverImageUrl(coverImageUrl)
                .communityId(communityId)
                .contextType(contextType != null ? contextType : Post.ContextType.GENERAL)
                .contextId(contextId)
                .tags(tags != null ? tags : Set.of())
                .readTimeMinutes(estimateReadTime(body))
                .build();

        if (publish) {
            article.setStatus(Article.ArticleStatus.PUBLISHED);
            article.setPublishedAt(Instant.now());
        }
        return articleRepo.save(article);
    }

    @Transactional
    public Article update(UUID articleId, UUID userId, String title, String body,
                          String coverImageUrl, Set<String> tags) {
        Article a = findArticle(articleId);
        if (!a.getAuthor().getId().equals(userId)) throw new ForbiddenException("Not your article");
        if (title        != null) a.setTitle(title);
        if (body         != null) { a.setBody(body); a.setReadTimeMinutes(estimateReadTime(body)); }
        if (coverImageUrl!= null) a.setCoverImageUrl(coverImageUrl);
        if (tags         != null) a.setTags(tags);
        return articleRepo.save(a);
    }

    @Transactional
    public Article publish(UUID articleId, UUID userId) {
        Article a = findArticle(articleId);
        if (!a.getAuthor().getId().equals(userId)) throw new ForbiddenException("Not your article");
        a.setStatus(Article.ArticleStatus.PUBLISHED);
        a.setPublishedAt(Instant.now());
        return articleRepo.save(a);
    }

    @Transactional(readOnly = true)
    public Article getById(UUID id) {
        Article a = findArticle(id);
        articleRepo.incrementViews(id);
        return a;
    }

    @Transactional(readOnly = true)
    public Page<Article> getByCommunity(UUID communityId, int page, int size) {
        return articleRepo.findByCommunityIdAndStatusOrderByPublishedAtDesc(
                communityId, Article.ArticleStatus.PUBLISHED, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Article> search(String q, int page, int size) {
        return articleRepo.search(q, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Article> getByContext(Post.ContextType type, UUID contextId, int page, int size) {
        return articleRepo.findByContextTypeAndContextIdAndStatus(
                type, contextId, Article.ArticleStatus.PUBLISHED, PageRequest.of(page, size));
    }

    private Article findArticle(UUID id) {
        return articleRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found"));
    }

    private int estimateReadTime(String body) {
        if (body == null) return 0;
        int words = body.split("\\s+").length;
        return Math.max(1, words / 200);  // avg 200 wpm
    }
}

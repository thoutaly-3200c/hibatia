package com.collegeconnect.content.service;

import com.collegeconnect.content.entity.Article;
import com.collegeconnect.content.entity.Post;
import com.collegeconnect.content.repository.ArticleRepository;
import com.collegeconnect.content.repository.PostRepository;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class PostService {

    private final PostRepository postRepo;
    private final UserRepository userRepo;

    @Transactional
    public Post create(UUID authorId, String content, UUID communityId,
                       Post.ContextType contextType, UUID contextId, Set<String> tags) {
        User author = userRepo.findActiveById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Post post = Post.builder()
                .author(author).content(content)
                .communityId(communityId)
                .contextType(contextType != null ? contextType : Post.ContextType.GENERAL)
                .contextId(contextId)
                .tags(tags != null ? tags : Set.of())
                .build();
        return postRepo.save(post);
    }

    @Transactional
    public Post update(UUID postId, UUID userId, String content, Set<String> tags) {
        Post post = findPost(postId);
        if (!post.getAuthor().getId().equals(userId)) throw new ForbiddenException("Not your post");
        if (content != null) post.setContent(content);
        if (tags    != null) post.setTags(tags);
        return postRepo.save(post);
    }

    @Transactional
    public void delete(UUID postId, UUID userId) {
        Post post = findPost(postId);
        if (!post.getAuthor().getId().equals(userId)) throw new ForbiddenException("Not your post");
        post.setIsDeleted(true);
        postRepo.save(post);
    }

    @Transactional(readOnly = true)
    public Post getById(UUID postId) {
        Post post = findPost(postId);
        postRepo.incrementViews(postId);
        return post;
    }

    @Transactional(readOnly = true)
    public Page<Post> getByCommunity(UUID communityId, int page, int size) {
        return postRepo.findByCommunityIdAndIsDeletedFalseOrderByCreatedAtDesc(
                communityId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Post> getByContext(Post.ContextType type, UUID contextId, int page, int size) {
        return postRepo.findByContextTypeAndContextIdAndIsDeletedFalse(
                type, contextId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Page<Post> getByAuthor(UUID authorId, int page, int size) {
        return postRepo.findByAuthorIdAndIsDeletedFalseOrderByCreatedAtDesc(
                authorId, PageRequest.of(page, size));
    }

    @Transactional
    public void toggleLike(UUID postId, boolean liked) {
        postRepo.updateLikes(postId, liked ? 1 : -1);
    }

    private Post findPost(UUID id) {
        return postRepo.findById(id)
                .filter(p -> !p.getIsDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));
    }
}

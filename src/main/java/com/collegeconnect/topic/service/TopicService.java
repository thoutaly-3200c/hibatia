package com.collegeconnect.topic.service;

import com.collegeconnect.community.entity.Community;
import com.collegeconnect.community.repository.CommunityRepository;
import com.collegeconnect.topic.entity.Topic;
import com.collegeconnect.topic.entity.TopicModule;
import com.collegeconnect.topic.repository.TopicModuleRepository;
import com.collegeconnect.topic.repository.TopicRepository;
import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.exception.*;
import com.collegeconnect.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service @RequiredArgsConstructor @Slf4j
public class TopicService {

    private final TopicRepository topicRepo;
    private final TopicModuleRepository moduleRepo;
    private final CommunityRepository   communityRepo;
    private final UserRepository        userRepo;

    @Transactional
    public Topic createTopic(UUID communityId, UUID userId, String name, String description,
                             String difficulty, String coverUrl) {
        Community community = communityRepo.findById(communityId)
                .orElseThrow(() -> new ResourceNotFoundException("Community not found"));
        User user = userRepo.findActiveById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String slug = communityId + "-" + name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        Topic topic = Topic.builder()
                .community(community).createdBy(user)
                .name(name).slug(slug).description(description)
                .difficultyLevel(difficulty).coverUrl(coverUrl).build();
        return topicRepo.save(topic);
    }

    @Transactional
    public TopicModule addModule(UUID topicId, UUID userId, String title, String description, int order) {
        Topic topic = findTopic(topicId);
        TopicModule module = TopicModule.builder()
                .topic(topic).title(title).description(description).orderIndex(order).build();
        topicRepo.incrementModuleCount(topicId);
        return moduleRepo.save(module);
    }

    @Transactional
    public void followTopic(UUID topicId, UUID userId) {
        topicRepo.incrementFollowers(topicId, 1);
        log.info("User {} followed topic {}", userId, topicId);
    }

    @Transactional
    public void unfollowTopic(UUID topicId, UUID userId) {
        topicRepo.incrementFollowers(topicId, -1);
    }

    @Transactional(readOnly = true)
    public Page<Topic> getByCommunity(UUID communityId, int page, int size) {
        return topicRepo.findByCommunityIdAndIsActiveTrue(communityId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Topic getBySlug(String slug) {
        return topicRepo.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + slug));
    }

    @Transactional(readOnly = true)
    public List<TopicModule> getModules(UUID topicId) {
        return moduleRepo.findByTopicIdAndIsActiveTrueOrderByOrderIndex(topicId);
    }

    private Topic findTopic(UUID id) {
        return topicRepo.findById(id).filter(Topic::getIsActive)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found"));
    }
}

package com.collegeconnect.user.repository;

import com.collegeconnect.user.entity.User;
import com.collegeconnect.user.entity.UserFollow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserFollowRepository extends JpaRepository<UserFollow, UserFollow.UserFollowId> {

    boolean existsByFollowerIdAndFollowingId(UUID followerId, UUID followingId);

    Optional<UserFollow> findByFollowerIdAndFollowingId(UUID followerId, UUID followingId);

    Page<UserFollow> findByFollowerId(UUID followerId, Pageable pageable);

    Page<UserFollow> findByFollowingId(UUID followingId, Pageable pageable);

    @Query("SELECT COUNT(f) FROM UserFollow f WHERE f.following.id = :userId")
    long countFollowers(UUID userId);

    @Query("SELECT COUNT(f) FROM UserFollow f WHERE f.follower.id = :userId")
    long countFollowing(UUID userId);
}

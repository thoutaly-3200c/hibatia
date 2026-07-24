package com.collegeconnect.community.repository;
import com.collegeconnect.community.entity.Community;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CommunityRepository extends JpaRepository<Community, UUID> {
    Optional<Community> findBySlugAndIsActiveTrue(String slug);
    boolean existsBySlug(String slug);
    Page<Community> findByIsActiveTrueAndVisibility(Community.Visibility v, Pageable p);
    Page<Community> findByIsActiveTrueAndCategoryIgnoreCase(String category, Pageable p);
    @Query("SELECT c FROM Community c WHERE c.isActive=true AND (LOWER(c.name) LIKE LOWER(CONCAT('%',:q,'%')) OR LOWER(c.category) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<Community> search(String q, Pageable p);
    @Modifying @Query("UPDATE Community c SET c.memberCount = c.memberCount + :delta WHERE c.id = :id")
    void updateMemberCount(UUID id, long delta);
}

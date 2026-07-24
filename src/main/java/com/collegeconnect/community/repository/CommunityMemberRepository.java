package com.collegeconnect.community.repository;
import com.collegeconnect.community.entity.CommunityMember;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CommunityMemberRepository extends JpaRepository<CommunityMember, CommunityMember.CommunityMemberId> {
    Optional<CommunityMember> findByCommunityIdAndUserId(UUID communityId, UUID userId);
    boolean existsByCommunityIdAndUserId(UUID communityId, UUID userId);
    Page<CommunityMember> findByCommunityIdAndStatus(UUID communityId, CommunityMember.MemberStatus status, Pageable p);
    Page<CommunityMember> findByUserIdAndStatus(UUID userId, CommunityMember.MemberStatus status, Pageable p);
    boolean existsByCommunityIdAndUserIdAndRole(UUID communityId, UUID userId, CommunityMember.MemberRole role);
}

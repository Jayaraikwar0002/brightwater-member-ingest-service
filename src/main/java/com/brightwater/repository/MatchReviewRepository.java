package com.brightwater.repository;

import com.brightwater.entity.MatchReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface MatchReviewRepository extends JpaRepository<MatchReview, UUID> {

    boolean existsByTenantIdAndSourceRecordIdAndCandidateMemberId(
            UUID tenantId, UUID sourceRecordId, UUID candidateMemberId);

    List<MatchReview> findByTenantIdAndStatus(UUID tenantId, String status);

    long countByTenantIdAndStatus(UUID tenantId, String status);

    @Modifying(flushAutomatically = true)
    @Query("update MemberIdentity x set x.memberId = :to where x.tenantId = :tenantId and x.memberId = :from")
    void reassign(UUID tenantId, UUID from, UUID to);

    MatchReview[] findByTenantIdAndCandidateMemberId(UUID tenantId, UUID from);

}



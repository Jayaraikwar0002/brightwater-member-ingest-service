package com.brightwater.repository;

import com.brightwater.entity.CareOutcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CareOutcomeRepository extends JpaRepository<CareOutcome, UUID> {
    boolean existsByTenantIdAndMemberIdAndOutcome(UUID tenantId, UUID memberId, String outcome);

    Optional<CareOutcome> findFirstByTenantIdAndMemberIdOrderByCreatedAtDesc(UUID tenantId, UUID memberId);
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update MemberIdentity x set x.memberId = :to "
            + "where x.tenantId = :tenantId and x.memberId = :from")
    void reassign(@Param("tenantId") UUID tenantId,
                  @Param("from") UUID from,
                  @Param("to") UUID to);
}

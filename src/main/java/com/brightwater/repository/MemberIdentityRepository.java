package com.brightwater.repository;

import com.brightwater.entity.MemberIdentity;
import com.brightwater.entity.MemberIdentityId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberIdentityRepository extends JpaRepository<MemberIdentity, MemberIdentityId> {

    Optional<MemberIdentity> findByTenantIdAndSourceAndSourceMemberId(UUID tenantId, String source, String sourceMemberId);

    Optional<MemberIdentity> findFirstByTenantIdAndSourceMemberId(UUID tenantId, String sourceMemberId);

    List<MemberIdentity> findByTenantIdAndMemberId(UUID tenantId, UUID memberId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update MemberIdentity x set x.memberId = :to "
            + "where x.tenantId = :tenantId and x.memberId = :from")
    void reassign(@Param("tenantId") UUID tenantId,
                  @Param("from") UUID from,
                  @Param("to") UUID to);
}
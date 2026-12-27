package com.brightwater.repository;

import com.brightwater.entity.ClinicalEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.UUID;

public interface ClinicalEventRepository extends JpaRepository<ClinicalEvent, UUID> {

    boolean existsByTenantIdAndSourceAndSourceMemberIdAndCodeAndServiceDate(
            UUID tenantId, String source, String sourceMemberId, String code, LocalDate serviceDate);

    @Query("select min(c.serviceDate) from ClinicalEvent c, MemberIdentity i "
            + "where i.tenantId = c.tenantId and i.source = c.source "
            + "and i.sourceMemberId = c.sourceMemberId "
            + "and i.tenantId = :tenantId and i.memberId = :memberId "
            + "and c.code = :code and c.note = 'closes_gap' "
            + "and c.serviceDate > :after and c.serviceDate <= :until")
    LocalDate findClosingDate(@Param("tenantId") UUID tenantId,
                              @Param("memberId") UUID memberId,
                              @Param("code") String code,
                              @Param("after") LocalDate after,
                              @Param("until") LocalDate until);
}
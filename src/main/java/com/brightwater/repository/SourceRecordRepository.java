package com.brightwater.repository;

import com.brightwater.entity.SourceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SourceRecordRepository extends JpaRepository<SourceRecord, UUID> {

    boolean existsByTenantIdAndSourceAndRecordTypeAndFingerprint(
            UUID tenantId, String source, String recordType, String fingerprint);

    List<SourceRecord> findByTenantIdAndRecordTypeAndStatusOrderByEventTimeAscSourceMemberIdAscFingerprintAsc(
            UUID tenantId, String recordType, String status);

    @Query("select s from SourceRecord s, MemberIdentity i "
            + "where i.tenantId = s.tenantId and i.source = s.source "
            + "and i.sourceMemberId = s.sourceMemberId "
            + "and i.tenantId = :tenantId and i.memberId = :memberId "
            + "and s.recordType = 'MEMBER' and s.status = 'ACCEPTED' "
            + "order by s.eventTime, s.sourceMemberId, s.fingerprint")
    List<SourceRecord> findForMember(@Param("tenantId") UUID tenantId,
                                     @Param("memberId") UUID memberId);

    long countByTenantIdAndStatus(UUID tenantId, String status);
}
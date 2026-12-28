package com.brightwater.service;

import com.brightwater.dto.GapView;
import com.brightwater.dto.MemberView;
import com.brightwater.entity.AuditLog;
import com.brightwater.entity.Member;
import com.brightwater.entity.MemberIdentity;
import com.brightwater.exception.ApiException;
import com.brightwater.repository.AuditLogRepository;
import com.brightwater.repository.CareGapRepository;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MemberService {

    private final MemberRepository members;
    private final MemberIdentityRepository identities;
    private final CareGapRepository gaps;
    private final AuditLogRepository auditLog;
    private final UUID tenantId;

    public MemberService(MemberRepository members, MemberIdentityRepository identities,
                         CareGapRepository gaps, AuditLogRepository auditLog,
                         @Value("${app.load.tenant-id}") UUID tenantId) {
        this.members = members;
        this.identities = identities;
        this.gaps = gaps;
        this.auditLog = auditLog;
        this.tenantId = tenantId;
    }

    @Transactional
    public MemberView getMember(String id, String username, boolean hidePhone) {
        UUID memberId = resolveId(id);
        Member m = members.findByTenantIdAndId(tenantId, memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Member not found"));

        List<String> sourceIds = identities.findByTenantIdAndMemberId(tenantId, memberId).stream()
                .map(MemberIdentity::getSourceMemberId).toList();

        List<GapView> gapViews = gaps.findByTenantIdAndMemberId(tenantId, memberId).stream()
                .map(g -> new GapView(g.getMeasure(), g.getMeasureYear(), g.getStatus(),
                        g.getClosedOn(), g.isContactable()))
                .toList();

        auditLog.save(new AuditLog(tenantId, username, "VIEW_MEMBER", memberId));

        return new MemberView(m.getId(), sourceIds, m.getFirstName(), m.getLastName(),
                m.getBirthYear(), hidePhone ? null : m.getPhone(), m.getPreferredLanguage(),
                m.getRiskLevel(), m.getCareManager(), m.getEnrollmentStatus(),
                m.isDoNotContact(), m.isDeceased(), m.getLastContactAt(),
                m.getLastContactOutcome(), gapViews);
    }

    public UUID resolveId(String id) {
        var bySource = identities.findFirstByTenantIdAndSourceMemberId(tenantId, id);
        if (bySource.isPresent()) return bySource.get().getMemberId();
        try {
            UUID uuid = UUID.fromString(id);
            if (!identities.findByTenantIdAndMemberId(tenantId, uuid).isEmpty()) return uuid;
        } catch (IllegalArgumentException ignored) {
            // not a UUID
        }
        throw new ApiException(HttpStatus.NOT_FOUND, "Member not found");
    }
}
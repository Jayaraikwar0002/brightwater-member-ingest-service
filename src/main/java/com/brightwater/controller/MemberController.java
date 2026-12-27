package com.brightwater.controller;

import com.brightwater.entity.AuditLog;
import com.brightwater.entity.Member;
import com.brightwater.entity.MemberIdentity;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.repository.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import com.brightwater.repository.AuditLogRepository;
import com.brightwater.repository.CareGapRepository;

import java.security.Principal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class MemberController {

    record GapView(String measure, int measureYear, String status, LocalDate closedOn, boolean contactable) {
    }

    record MemberView(UUID id, List<String> sourceMemberIds, String firstName, String lastName,
                      Integer birthYear, String phone, String preferredLanguage, String riskLevel,
                      String careManager, String enrollmentStatus, boolean doNotContact,
                      boolean deceased, OffsetDateTime lastContactAt, String lastContactOutcome,
                      List<GapView> gaps) {
    }

    private final MemberRepository members;
    private final MemberIdentityRepository identities;
    private final CareGapRepository gaps;
    private final AuditLogRepository auditLog;
    private final UUID tenantId;

    MemberController(MemberRepository members, MemberIdentityRepository identities,
                     CareGapRepository gaps, AuditLogRepository auditLog,
                     @Value("${app.load.tenant-id}") UUID tenantId) {
        this.members = members;
        this.identities = identities;
        this.gaps = gaps;
        this.auditLog = auditLog;
        this.tenantId = tenantId;
    }

    @GetMapping("/members/{id}")
    @Transactional
    public MemberView get(@PathVariable("id") String id, Principal principal,
                          HttpServletRequest request) {
        UUID memberId = resolveId(id);
        Member m = members.findByTenantIdAndId(tenantId, memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        List<String> sourceIds = identities.findByTenantIdAndMemberId(tenantId, memberId).stream()
                .map(MemberIdentity::getSourceMemberId).toList();
        List<GapView> gapViews = gaps.findByTenantIdAndMemberId(tenantId, memberId).stream()
                .map(g -> new GapView(g.getMeasure(), g.getMeasureYear(), g.getStatus(),
                        g.getClosedOn(), g.isContactable()))
                .toList();

        auditLog.save(new AuditLog(tenantId, principal == null ? "anonymous" : principal.getName(),
                "VIEW_MEMBER", memberId));

        String phone = request.isUserInRole("AGENT") ? null : m.getPhone();

        return new MemberView(m.getId(), sourceIds, m.getFirstName(), m.getLastName(),
                m.getBirthYear(), phone, m.getPreferredLanguage(), m.getRiskLevel(),
                m.getCareManager(), m.getEnrollmentStatus(), m.isDoNotContact(), m.isDeceased(),
                m.getLastContactAt(), m.getLastContactOutcome(), gapViews);
    }


    private UUID resolveId(String id) {
        var bySource = identities.findFirstByTenantIdAndSourceMemberId(tenantId, id);
        if (bySource.isPresent()) return bySource.get().getMemberId();
        try {
            UUID uuid = UUID.fromString(id);
            if (!identities.findByTenantIdAndMemberId(tenantId, uuid).isEmpty()) return uuid;
        } catch (IllegalArgumentException ignored) {
            // not a UUID
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
}
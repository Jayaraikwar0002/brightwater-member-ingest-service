package com.brightwater.service;

import com.brightwater.entity.Member;
import com.brightwater.repository.CareGapRepository;
import com.brightwater.repository.MatchReviewRepository;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.repository.MemberRepository;
import com.brightwater.repository.SourceRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class SmsEligibilityService {

    private final MemberRepository members;
    private final CareGapRepository gaps;
    private final MatchReviewRepository reviews;
    private final SourceRecordRepository records;
    private final MemberIdentityRepository identities;
    private final UUID tenantId;

    public SmsEligibilityService(MemberRepository members, CareGapRepository gaps,
                                 MatchReviewRepository reviews, SourceRecordRepository records,
                                 MemberIdentityRepository identities,
                                 @Value("${app.load.tenant-id}") UUID tenantId) {
        this.members = members;
        this.gaps = gaps;
        this.reviews = reviews;
        this.records = records;
        this.identities = identities;
        this.tenantId = tenantId;
    }

    @Transactional(readOnly = true)
    public List<Member> eligible() {
        Set<UUID> pending = new HashSet<>();
        for (var review : reviews.findByTenantIdAndStatus(tenantId, "PENDING")) {
            var r = records.findById(review.getSourceRecordId()).orElseThrow();
            pending.add(review.getCandidateMemberId());
            pending.add(identities.findByTenantIdAndSourceAndSourceMemberId(
                    tenantId, r.getSource(), r.getSourceMemberId()).orElseThrow().getMemberId());
        }

        List<Member> all = members.findByTenantId(tenantId);
        Set<String> blockedPhones = new HashSet<>();
        for (Member m : all) {
            if (m.getPhone() != null && (m.isDoNotContact() || m.isDeceased())) {
                blockedPhones.add(m.getPhone());
            }
        }

        return all.stream()
                .filter(m -> !m.isDoNotContact() && !m.isDeceased())
                .filter(m -> m.getPhone() != null && !blockedPhones.contains(m.getPhone()))
                .filter(m -> !pending.contains(m.getId()))
                .filter(m -> gaps.findByTenantIdAndMemberId(tenantId, m.getId()).stream()
                        .anyMatch(g -> "OPEN".equals(g.getStatus()) && g.isContactable()))
                .toList();
    }
}

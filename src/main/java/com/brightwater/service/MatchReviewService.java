package com.brightwater.service;


import com.brightwater.entity.AuditLog;
import com.brightwater.repository.AuditLogRepository;
import com.brightwater.repository.MatchReviewRepository;
import com.brightwater.repository.MemberRepository;
import com.brightwater.repository.SourceRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class MatchReviewService {

    public record Person(String firstName, String lastName, Integer birthYear, String phone) {
    }

    public record Review(UUID id, Person incoming, UUID candidateMemberId, Person candidate, Object evidence) {
    }

    private final MatchReviewRepository reviews;
    private final SourceRecordRepository records;
    private final MemberRepository members;
    private final AuditLogRepository auditLog;
    private final MergeService merger;
    private final UUID tenantId;

    public MatchReviewService(MatchReviewRepository reviews, SourceRecordRepository records, MemberRepository members, AuditLogRepository auditLog, MergeService merger, @Value("${app.load.tenant-id}") UUID tenantId) {

        this.reviews = reviews;
        this.records = records;
        this.members = members;
        this.auditLog = auditLog;
        this.merger = merger;
        this.tenantId = tenantId;
    }

    @Transactional(readOnly = true)
    public List<Review> pending() {

        return reviews.findByTenantIdAndStatus(tenantId, "PENDING").stream().map(r -> {

            var d = records.findById(r.getSourceRecordId()).filter(s -> tenantId.equals(s.getTenantId())).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)).getPayload();
            var m = members.findByTenantIdAndId(tenantId, r.getCandidateMemberId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

            return new Review(r.getId(), new Person(d.path("first_name").asString(""), d.path("last_name").asString(""), d.path("birth_year").asInt(0), d.path("phone").asString("")), m.getId(), new Person(m.getFirstName(), m.getLastName(), m.getBirthYear(), m.getPhone()), r.getEvidence());
        }).toList();
    }

    @Transactional
    public void decide(UUID id, String decision, String actor) {

        boolean approve = "APPROVE".equals(decision);

        if (!approve && !"REJECT".equals(decision)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision must be APPROVE or REJECT");
        }

        var review = reviews.findById(id).filter(r -> tenantId.equals(r.getTenantId())).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        merger.decide(id, approve);
        auditLog.save(new AuditLog(tenantId, actor, approve ? "MATCH_APPROVE" : "MATCH_REJECT", review.getCandidateMemberId()));
    }
}
package com.brightwater.service;


import com.brightwater.entity.CareOutcome;
import com.brightwater.exception.ApiException;
import com.brightwater.repository.CareOutcomeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
public class OutcomeService {

    private static final Set<String> ALLOWED = Set.of(
            "REACHED", "VOICEMAIL", "NO_ANSWER", "WRONG_NUMBER", "OPTED_OUT", "DECEASED");

    private final CareOutcomeRepository outcomes;
    private final MemberService memberService;
    private final MergeService merger;
    private final UUID tenantId;

    public OutcomeService(CareOutcomeRepository outcomes, MemberService memberService,
                          MergeService merger,
                          @Value("${app.load.tenant-id}") UUID tenantId) {
        this.outcomes = outcomes;
        this.memberService = memberService;
        this.merger = merger;
        this.tenantId = tenantId;
    }

    @Transactional
    public void logOutcome(String id, String outcome, String username) {
        if (outcome == null || !ALLOWED.contains(outcome)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid outcome");
        }
        UUID memberId = memberService.resolveId(id);
        outcomes.save(new CareOutcome(UUID.randomUUID(), tenantId, memberId,
                outcome, username, Instant.now()));
        if (outcome.equals("OPTED_OUT") || outcome.equals("DECEASED")) {
            merger.mergeMember(memberId);
        }
    }
}

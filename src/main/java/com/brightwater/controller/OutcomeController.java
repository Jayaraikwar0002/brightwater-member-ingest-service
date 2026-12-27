package com.brightwater.controller;

import com.brightwater.entity.CareOutcome;
import com.brightwater.repository.CareOutcomeRepository;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.service.MergeService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class OutcomeController {

    record Request(String outcome) {
    }

    private static final Set<String> ALLOWED = Set.of(
            "REACHED", "VOICEMAIL", "NO_ANSWER", "WRONG_NUMBER", "OPTED_OUT", "DECEASED");

    private final CareOutcomeRepository outcomes;
    private final MemberIdentityRepository identities;
    private final MergeService merger;
    private final UUID tenantId;

    OutcomeController(CareOutcomeRepository outcomes, MemberIdentityRepository identities,
                      MergeService merger, @Value("${app.load.tenant-id}") UUID tenantId) {
        this.outcomes = outcomes;
        this.identities = identities;
        this.merger = merger;
        this.tenantId = tenantId;
    }

    @PostMapping("/members/{id}/outcomes")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public void log(@PathVariable("id") String id, @RequestBody Request body,
                    Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (body.outcome() == null || !ALLOWED.contains(body.outcome())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        UUID memberId = resolveId(id);
        outcomes.save(new CareOutcome(UUID.randomUUID(), tenantId, memberId,
                body.outcome(), principal.getName(), Instant.now()));
        if (body.outcome().equals("OPTED_OUT") || body.outcome().equals("DECEASED")) {
            merger.mergeMember(memberId);
        }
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

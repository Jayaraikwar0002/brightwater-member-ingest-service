package com.brightwater.controller;


import com.brightwater.repository.MatchReviewRepository;
import com.brightwater.repository.MemberRepository;
import com.brightwater.repository.SourceRecordRepository;
import com.brightwater.service.MergeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class MatchReviewController {

    record Person(String firstName, String lastName, Integer birthYear, String phone) {
    }

    record Review(UUID id, Person incoming, UUID candidateMemberId, Person candidate, Object evidence) {
    }

    private final MatchReviewRepository reviews;
    private final SourceRecordRepository records;
    private final MemberRepository members;
    private final UUID tenantId;
    private final MergeService merger;


    MatchReviewController(MatchReviewRepository reviews, SourceRecordRepository records,
                          MemberRepository members,
                          @Value("${app.load.tenant-id}") UUID tenantId, MergeService merger) {
        this.reviews = reviews;
        this.records = records;
        this.members = members;
        this.tenantId = tenantId;
        this.merger = merger;
    }

    @GetMapping("/match-reviews")
    public List<Review> pending() {
        return reviews.findByTenantIdAndStatus(tenantId, "PENDING").stream().map(r -> {
            var d = records.findById(r.getSourceRecordId()).orElseThrow().getPayload();
            var m = members.findByTenantIdAndId(tenantId, r.getCandidateMemberId()).orElseThrow();
            return new Review(r.getId(),
                    new Person(d.path("first_name").asString(""), d.path("last_name").asString(""),
                            d.path("birth_year").asInt(0), d.path("phone").asString("")),
                    m.getId(),
                    new Person(m.getFirstName(), m.getLastName(), m.getBirthYear(), m.getPhone()),
                    r.getEvidence());
        }).toList();
    }
    record Decision(String decision) {}

    @PostMapping("/match-reviews/{id}/decision")
    public void decide(@PathVariable("id") UUID id, @RequestBody Decision body, Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        boolean approve = "APPROVE".equals(body.decision());
        if (!approve && !"REJECT".equals(body.decision())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        merger.decide(id, approve);
    }
}
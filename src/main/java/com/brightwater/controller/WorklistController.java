package com.brightwater.controller;

import com.brightwater.entity.CareOutcome;
import com.brightwater.entity.Member;
import com.brightwater.repository.CareGapRepository;
import com.brightwater.repository.CareOutcomeRepository;
import com.brightwater.repository.MemberSearchRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class WorklistController {

    record Item(UUID id, String firstName, String lastName, String phone, String preferredLanguage,
                String riskLevel, Instant lastContactAt, List<String> openGaps) {
    }

    private record Ranked(Member member, Instant lastContact) {
    }

    private final MemberSearchRepository members;
    private final CareGapRepository gaps;
    private final CareOutcomeRepository outcomes;
    private final UUID tenantId;

    WorklistController(MemberSearchRepository members, CareGapRepository gaps,
                       CareOutcomeRepository outcomes,
                       @Value("${app.load.tenant-id}") UUID tenantId) {
        this.members = members;
        this.gaps = gaps;
        this.outcomes = outcomes;
        this.tenantId = tenantId;
    }

    /** Highest risk first, then never contacted, then longest since contact. */
    @GetMapping("/worklist")
    public List<Item> worklist(@RequestParam("careManager") String careManager,
                               @RequestParam(name = "measure", required = false) String measure,
                               @RequestParam(name = "language", required = false) String language,
                               @RequestParam(name = "limit", defaultValue = "22") int limit,
                               HttpServletRequest request) {
        Comparator<Ranked> order = Comparator
                .<Ranked>comparingInt(r -> rank(r.member().getRiskLevel()))
                .thenComparing(Ranked::lastContact)
                .thenComparing(r -> r.member().getId());
        boolean hidePhone = request.isUserInRole("AGENT");

        return members.callable(tenantId, careManager).stream()
                .filter(m -> language == null || language.equalsIgnoreCase(m.getPreferredLanguage()))
                .map(m -> new Ranked(m, lastContact(m)))
                .sorted(order)
                .map(r -> toItem(r, hidePhone))
                .filter(i -> measure == null
                        || i.openGaps().stream().anyMatch(measure::equalsIgnoreCase))
                .limit(Math.max(1, Math.min(limit, 100)))
                .toList();
    }

    private Instant lastContact(Member m) {
        Instant fromFeed = m.getLastContactAt() == null
                ? Instant.EPOCH : m.getLastContactAt().toInstant();
        Instant logged = outcomes
                .findFirstByTenantIdAndMemberIdOrderByCreatedAtDesc(tenantId, m.getId())
                .map(CareOutcome::getCreatedAt).orElse(Instant.EPOCH);
        return logged.isAfter(fromFeed) ? logged : fromFeed;
    }

    private Item toItem(Ranked r, boolean hidePhone) {
        Member m = r.member();
        List<String> open = gaps.findByTenantIdAndMemberId(tenantId, m.getId()).stream()
                .filter(g -> "OPEN".equals(g.getStatus()))
                .map(g -> g.getMeasure()).toList();
        Instant last = r.lastContact().equals(Instant.EPOCH) ? null : r.lastContact();
        return new Item(m.getId(), m.getFirstName(), m.getLastName(),
                hidePhone ? null : m.getPhone(),
                m.getPreferredLanguage(), m.getRiskLevel(), last, open);
    }

    private static int rank(String risk) {
        return switch (risk == null ? "" : risk) {
            case "Very High" -> 0;
            case "High" -> 1;
            case "Moderate" -> 2;
            case "Low" -> 3;
            default -> 4;
        };
    }
}
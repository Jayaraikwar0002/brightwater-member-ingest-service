package com.brightwater.service;

import com.brightwater.entity.CareGap;
import com.brightwater.entity.MatchReview;
import com.brightwater.entity.Member;
import com.brightwater.entity.MemberIdentity;
import com.brightwater.entity.SourceRecord;
import com.brightwater.repository.CareGapRepository;
import com.brightwater.repository.CareOutcomeRepository;
import com.brightwater.repository.ClinicalEventRepository;
import com.brightwater.repository.MatchReviewRepository;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.repository.MemberRepository;
import com.brightwater.repository.SourceRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

@Service
public class MergeService {

    private static final Set<String> CONSENT_OK = Set.of("no", "n", "false", "0");
    private static final Set<String> MEASURES = Set.of("GSD", "BCS-E");
    private static final Map<String, String> NICKNAMES = Map.ofEntries(
            Map.entry("bill", "william"), Map.entry("will", "william"),
            Map.entry("bob", "robert"), Map.entry("rob", "robert"),
            Map.entry("liz", "elizabeth"), Map.entry("beth", "elizabeth"),
            Map.entry("mike", "michael"), Map.entry("jim", "james"),
            Map.entry("jon", "jonathan"), Map.entry("alex", "alejandro"),
            Map.entry("lupe", "guadalupe"));

    private final SourceRecordRepository records;
    private final MemberRepository members;
    private final MemberIdentityRepository identities;
    private final ClinicalEventRepository events;
    private final CareGapRepository gaps;
    private final MatchReviewRepository reviews;
    private final CareOutcomeRepository outcomes;
    private final ObjectMapper mapper;
    private final UUID tenantId;

    MergeService(SourceRecordRepository records, MemberRepository members, MemberIdentityRepository identities, ClinicalEventRepository events, CareGapRepository gaps, MatchReviewRepository reviews, CareOutcomeRepository outcomes, ObjectMapper mapper, @Value("${app.load.tenant-id}") UUID tenantId) {
        this.records = records;
        this.members = members;
        this.identities = identities;
        this.events = events;
        this.gaps = gaps;
        this.reviews = reviews;
        this.outcomes = outcomes;
        this.mapper = mapper;
        this.tenantId = tenantId;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void mergeAll() {
        Set<UUID> touched = new LinkedHashSet<>();
        records.findByTenantIdAndRecordTypeAndStatusOrderByEventTimeAscSourceMemberIdAscFingerprintAsc(
                        tenantId, "MEMBER", "ACCEPTED")
                .forEach(r -> touched.add(resolve(r)));
        touched.forEach(this::rebuild);
        blockDoubtfulPairs();
    }

    private UUID resolve(SourceRecord r) {
        Optional<MemberIdentity> linked = identities.findByTenantIdAndSourceAndSourceMemberId(
                tenantId, r.getSource(), r.getSourceMemberId());
        if (linked.isPresent()) return linked.get().getMemberId();

        JsonNode d = r.getPayload();
        String first = canonical(text(d, "first_name"));
        String last = lower(text(d, "last_name"));
        String sex = lower(text(d, "sex"));
        String phone = digits(text(d, "phone"));
        Integer year = d.path("birth_year").isInt() ? d.path("birth_year").asInt() : null;

        List<UUID> exact = new ArrayList<>();
        List<UUID> partial = new ArrayList<>();
        for (Member m : members.findCandidates(tenantId, phone, year, last)) {
            boolean sameName = first != null && last != null
                    && first.equals(canonical(m.getFirstName()))
                    && last.equals(lower(m.getLastName()));
            boolean sameYear = year != null && year.equals(m.getBirthYear());
            boolean samePhone = phone != null && phone.equals(m.getPhone());
            boolean sameSex = sex != null && sex.equals(lower(m.getSex()));

            if (sameName && sameYear && samePhone && sameSex) exact.add(m.getId());
            else if ((sameName && sameYear) || (samePhone && sameYear)) partial.add(m.getId());
        }

        UUID memberId;
        if (exact.size() == 1) {
            memberId = exact.get(0);
        } else {
            Member m = new Member();
            m.setId(UUID.randomUUID());
            m.setTenantId(tenantId);
            m.setFirstName(text(d, "first_name"));
            m.setLastName(text(d, "last_name"));
            m.setSex(text(d, "sex"));
            m.setBirthYear(year);
            m.setPhone(phone);
            members.save(m);
            memberId = m.getId();

            partial.addAll(exact); // two or more exact matches is also ambiguous
            partial.forEach(candidate -> addReview(r.getId(), candidate));
        }
        identities.save(new MemberIdentity(tenantId, r.getSource(), r.getSourceMemberId(), memberId));
        return memberId;
    }

    private void addReview(UUID sourceRecordId, UUID candidate) {
        if (reviews.existsByTenantIdAndSourceRecordIdAndCandidateMemberId(tenantId, sourceRecordId, candidate)) {
            return;
        }
        MatchReview review = new MatchReview();
        review.setId(UUID.randomUUID());
        review.setTenantId(tenantId);
        review.setSourceRecordId(sourceRecordId);
        review.setCandidateMemberId(candidate);
        review.setEvidence(mapper.createObjectNode().put("reason", "not a single full match"));
        reviews.save(review);
    }

    private void rebuild(UUID memberId) {
        // Oldest to newest, so later values win
        List<SourceRecord> rows = records.findForMember(tenantId, memberId);
        Member m = members.findByTenantIdAndId(tenantId, memberId).orElseThrow();

        Map<String, String> latest = new HashMap<>();
        Integer year = null;
        OffsetDateTime contactAt = null;
        String contactOutcome = null;
        boolean doNotContact = false;
        boolean deceased = false;

        for (SourceRecord r : rows) {
            JsonNode d = r.getPayload();
            for (String field : List.of("first_name", "last_name", "sex", "preferred_language",
                    "risk_level", "care_manager", "enrollment_status")) {
                String value = text(d, field);
                if (value != null) latest.put(field, value);
            }
            String phone = digits(text(d, "phone"));
            if (phone != null) latest.put("phone", phone);
            if (d.path("birth_year").isInt()) year = d.path("birth_year").asInt();

            OffsetDateTime at = time(text(d, "last_contact_at"));
            if (at != null && (contactAt == null || !at.isBefore(contactAt))) {
                contactAt = at;
                contactOutcome = text(d, "last_contact_outcome");
            }
            String optOut = lower(text(d, "outreach_opt_out"));
            doNotContact |= optOut == null || !CONSENT_OK.contains(optOut);
            deceased |= "deceased".equalsIgnoreCase(text(d, "enrollment_status"));
        }

        // Outcomes logged by care managers survive every later ingest
        doNotContact |= outcomes.existsByTenantIdAndMemberIdAndOutcome(tenantId, memberId, "OPTED_OUT");
        deceased |= outcomes.existsByTenantIdAndMemberIdAndOutcome(tenantId, memberId, "DECEASED");

        m.setFirstName(latest.get("first_name"));
        m.setLastName(latest.get("last_name"));
        m.setSex(latest.get("sex"));
        m.setBirthYear(year);
        m.setPhone(latest.get("phone"));
        m.setPreferredLanguage(latest.get("preferred_language"));
        m.setRiskLevel(latest.get("risk_level"));
        m.setCareManager(latest.get("care_manager"));
        m.setEnrollmentStatus(deceased ? "deceased" : latest.get("enrollment_status"));
        m.setLastContactAt(contactAt);
        m.setLastContactOutcome(contactOutcome);
        m.setDoNotContact(doNotContact);
        m.setDeceased(deceased);
        m.setUpdatedAt(OffsetDateTime.now());

        rebuildGaps(memberId, rows, latest.get("preferred_language"), !doNotContact && !deceased);
    }

    private void rebuildGaps(UUID memberId, List<SourceRecord> rows, String language, boolean contactable) {
        gaps.deleteForMember(tenantId, memberId); // also flushes the member changes
        if (rows.isEmpty()) return;

        OffsetDateTime newest = rows.get(rows.size() - 1).getEventTime();
        LocalDate snapshot = newest.toLocalDate();

        Set<String> open = new TreeSet<>();
        for (SourceRecord r : rows) {
            if (r.getEventTime().isEqual(newest)) {
                r.getPayload().path("open_gaps").forEach(g -> open.add(g.asString()));
            }
        }
        open.retainAll(MEASURES);

        for (String measure : open) {
            LocalDate closedOn = events.findClosingDate(tenantId, memberId, measure,
                    snapshot, LocalDate.of(snapshot.getYear(), 12, 31));
            gaps.save(new CareGap(tenantId, memberId, measure, snapshot.getYear(),
                    closedOn == null ? "OPEN" : "CLOSED", closedOn, language, contactable));
        }
    }

    /**
     * Possible duplicates where either side is opted out or deceased: contact neither.
     */
    private void blockDoubtfulPairs() {
        for (MatchReview review : reviews.findByTenantIdAndStatus(tenantId, "PENDING")) {
            SourceRecord r = records.findById(review.getSourceRecordId()).orElseThrow();
            UUID other = identities.findByTenantIdAndSourceAndSourceMemberId(
                    tenantId, r.getSource(), r.getSourceMemberId()).orElseThrow().getMemberId();

            if (isProtected(review.getCandidateMemberId()) || isProtected(other)) {
                gaps.blockContact(tenantId, review.getCandidateMemberId());
                gaps.blockContact(tenantId, other);
            }
        }
    }

    private boolean isProtected(UUID memberId) {
        Member m = members.findByTenantIdAndId(tenantId, memberId).orElseThrow();
        return m.isDoNotContact() || m.isDeceased();
    }

    private static String text(JsonNode node, String field) {
        String value = node.path(field).asString("").trim();
        return node.path(field).isNull() || value.isEmpty() ? null : value;
    }

    private static String lower(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String canonical(String firstName) {
        String name = lower(firstName);
        return name == null ? null : NICKNAMES.getOrDefault(name, name);
    }

    private static String digits(String phone) {
        if (phone == null) return null;
        String d = phone.replaceAll("\\D", "");
        if (d.length() == 11 && d.startsWith("1")) d = d.substring(1);
        return d.length() == 10 && !d.equals("0000000000") ? d : null;
    }

    private static OffsetDateTime time(String value) {
        if (value == null) return null;
        try {
            return OffsetDateTime.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    @Transactional
    public void mergeMember(UUID memberId) {
        rebuild(memberId);
        blockDoubtfulPairs();
    }


    @Transactional
    public void decide(UUID reviewId, boolean approve) {
        MatchReview review = reviews.findById(reviewId)
                .filter(x -> tenantId.equals(x.getTenantId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!"PENDING".equals(review.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        SourceRecord r = records.findById(review.getSourceRecordId()).orElseThrow();
        UUID from = identities.findByTenantIdAndSourceAndSourceMemberId(
                tenantId, r.getSource(), r.getSourceMemberId()).orElseThrow().getMemberId();
        UUID to = review.getCandidateMemberId();
        review.setStatus(approve ? "APPROVED" : "REJECTED");

        if (approve && !from.equals(to)) {
            for (MatchReview other : reviews.findByTenantIdAndCandidateMemberId(tenantId, from)) {
                if (reviews.existsByTenantIdAndSourceRecordIdAndCandidateMemberId(
                        tenantId, other.getSourceRecordId(), to)) {
                    reviews.delete(other);
                } else {
                    other.setCandidateMemberId(to);
                }
            }
            identities.reassign(tenantId, from, to);
            outcomes.reassign(tenantId, from, to);
            gaps.deleteForMember(tenantId, from);
            members.delete(members.findByTenantIdAndId(tenantId, from).orElseThrow());
            rebuild(to);
        } else {
            rebuild(from);
            if (!from.equals(to)) rebuild(to);
        }
        blockDoubtfulPairs();
    }
}



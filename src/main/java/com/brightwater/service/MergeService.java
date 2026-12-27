package com.brightwater.service;

import com.brightwater.entity.MatchReview;
import com.brightwater.entity.Member;
import com.brightwater.entity.MemberIdentity;
import com.brightwater.entity.SourceRecord;
import com.brightwater.repository.MatchReviewRepository;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.repository.MemberRepository;
import com.brightwater.repository.SourceRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
    private final MatchReviewRepository reviews;
    private final ObjectMapper mapper;
    private final UUID tenantId;

    MergeService(SourceRecordRepository records, MemberRepository members,
                 MemberIdentityRepository identities,
                 MatchReviewRepository reviews,
                 ObjectMapper mapper,
                 @Value("${app.load.tenant-id}") UUID tenantId) {
        this.records = records;
        this.members = members;
        this.identities = identities;
        this.reviews = reviews;
        this.mapper = mapper;
        this.tenantId = tenantId;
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





}



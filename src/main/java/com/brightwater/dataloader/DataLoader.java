package com.brightwater.dataloader;


import com.brightwater.entity.ClinicalEvent;
import com.brightwater.entity.SourceRecord;
import com.brightwater.repository.ClinicalEventRepository;
import com.brightwater.repository.SourceRecordRepository;
import com.brightwater.service.MergeService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;


@Component
public class DataLoader implements ApplicationRunner {

    private static final String SOURCE = "brightwater";

    private final SourceRecordRepository records;
    private final ClinicalEventRepository events;
    private final ObjectMapper mapper;
    private final Path dir;
    private final UUID tenantId;
    private final MergeService merger;


    DataLoader(SourceRecordRepository records, ClinicalEventRepository events, ObjectMapper mapper,
               @Value("${app.load.dir:}") String dir,
               @Value("${app.load.tenant-id}") UUID tenantId, MergeService merger) {
        this.records = records;
        this.events = events;
        this.mapper = mapper;
        this.dir = dir.isBlank() ? null : Path.of(dir);
        this.tenantId = tenantId;
        this.merger = merger;
    }

    @Transactional
    public void load(JsonNode root) throws Exception {
        if (root.hasNonNull("snapshot_date")) {
            OffsetDateTime eventTime = LocalDate.parse(root.get("snapshot_date").asString())
                    .atStartOfDay().atOffset(ZoneOffset.UTC);
            for (JsonNode row : root.path("data")) {
                String memberId = row.path("member_id").asString("");
                saveRaw("MEMBER", memberId, eventTime, row,
                        memberId.isBlank() ? "missing member_id" : null);
            }
        } else {
            for (JsonNode row : root.path("data")) {
                saveClaim(row);
            }
        }
    }

    private void saveClaim(JsonNode row) throws Exception {
        String memberId = row.path("member_id").asString("");
        String code = row.path("code").asString("");
        LocalDate serviceDate = parseDate(row.path("service_date").asString(""));

        if (memberId.isBlank() || code.isBlank() || serviceDate == null) {
            saveRaw("CLAIM", memberId, null, row, "missing or invalid claim fields");
            return;
        }
        if (events.existsByTenantIdAndSourceAndSourceMemberIdAndCodeAndServiceDate(
                tenantId, SOURCE, memberId, code, serviceDate)) {
            return;
        }
        ClinicalEvent e = new ClinicalEvent();
        e.setId(UUID.randomUUID());
        e.setTenantId(tenantId);
        e.setSource(SOURCE);
        e.setSourceMemberId(memberId);
        e.setCode(code);
        e.setServiceDate(serviceDate);
        e.setReceivedDate(parseDate(row.path("received_date").asString("")));
        e.setNote(row.path("note").asString(null));
        events.save(e);
    }

    private void saveRaw(String type, String memberId, OffsetDateTime eventTime,
                         JsonNode row, String problem) throws Exception {
        // Sorted keys, so field order does not change the fingerprint
        String json = mapper.writeValueAsString(mapper.convertValue(row, TreeMap.class));
        String fingerprint = sha256(eventTime + "|" + json);
        if (records.existsByTenantIdAndSourceAndRecordTypeAndFingerprint(
                tenantId, SOURCE, type, fingerprint)) {
            return;
        }
        SourceRecord r = new SourceRecord();
        r.setId(UUID.randomUUID());
        r.setTenantId(tenantId);
        r.setSource(SOURCE);
        r.setRecordType(type);
        r.setSourceMemberId(memberId.isBlank() ? null : memberId);
        r.setEventTime(eventTime);
        r.setFingerprint(fingerprint);
        r.setPayload(row);
        r.setStatus(problem == null ? "ACCEPTED" : "QUARANTINED");
        r.setQuarantineReason(problem);
        records.save(r);
    }

    private static LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String sha256(String value) throws NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (dir == null) return;
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".json")).sorted().toList()) {
                load(mapper.readTree(file.toFile()));
            }
        }
        merger.mergeAll();
    }
}
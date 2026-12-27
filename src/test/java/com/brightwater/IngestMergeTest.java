package com.brightwater;


import com.brightwater.dataloader.DataLoader;
import com.brightwater.entity.CareGap;
import com.brightwater.entity.Member;
import com.brightwater.repository.CareGapRepository;
import com.brightwater.repository.ClinicalEventRepository;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.repository.MemberRepository;
import com.brightwater.repository.SourceRecordRepository;
import com.brightwater.service.MergeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/brightwater_test?createDatabaseIfNotExist=true",
        "app.load.dir="
})
class IngestMergeTest {

    static final UUID TENANT = UUID.randomUUID();

    @DynamicPropertySource
    static void tenant(DynamicPropertyRegistry registry) {
        registry.add("app.load.tenant-id", TENANT::toString);
    }

    @Autowired DataLoader loader;
    @Autowired MergeService merger;
    @Autowired ObjectMapper mapper;
    @Autowired MemberRepository members;
    @Autowired MemberIdentityRepository identities;
    @Autowired CareGapRepository gaps;
    @Autowired ClinicalEventRepository events;
    @Autowired SourceRecordRepository records;

    @Test
    void replayChangesNothing() throws Exception {
        member("2026-12-16", "T-1", "Asha", "Replay", "4075550201", "N");
        claim("T-1", "GSD", "2026-12-18");
        UUID id = memberId("T-1");
        long recordCount = recordCount();
        long eventCount = events.count();

        member("2026-12-16", "T-1", "Asha", "Replay", "4075550201", "N");
        claim("T-1", "GSD", "2026-12-18");

        assertEquals(id, memberId("T-1"));
        assertEquals(recordCount, recordCount());
        assertEquals(eventCount, events.count());
        assertEquals(2, gaps.findByTenantIdAndMemberId(TENANT, id).size());
    }

    @Test
    void claimArrivingBeforeMemberStillClosesGap() throws Exception {
        claim("T-2", "GSD", "2026-12-18");
        member("2026-12-16", "T-2", "Bina", "Lateclaim", "4075550202", "N");

        assertEquals("CLOSED", gap("T-2", "GSD").getStatus());
        assertEquals(LocalDate.parse("2026-12-18"), gap("T-2", "GSD").getClosedOn());
        assertEquals("OPEN", gap("T-2", "BCS-E").getStatus());
    }

    @Test
    void claimBeforeSnapshotDoesNotCloseGap() throws Exception {
        member("2026-12-16", "T-3", "Charu", "Oldclaim", "4075550203", "N");
        claim("T-3", "GSD", "2026-12-01");

        assertEquals("OPEN", gap("T-3", "GSD").getStatus());
    }

    @Test
    void olderOrBlankValuesDoNotOverwrite() throws Exception {
        member("2026-12-16", "T-4", "Deepa", "Ordering", "4075550204", "N");
        member("2026-12-01", "T-4", "Deepa", "Ordering", "4075550999", "N");
        member("2026-12-17", "T-4", "Deepa", "Ordering", "", "N");

        assertEquals("4075550204", golden("T-4").getPhone());
    }

    @Test
    void optOutSurvivesNewerRecord() throws Exception {
        member("2026-12-16", "T-5", "Esha", "Consent", "4075550205", "Y");
        member("2026-12-17", "T-5", "Esha", "Consent", "4075550205", "N");

        assertTrue(golden("T-5").isDoNotContact());
    }

    private void member(String snapshot, String id, String first, String last,
                        String phone, String optOut) throws Exception {
        load("""
                {"snapshot_date":"%s","data":[{"member_id":"%s","first_name":"%s","last_name":"%s",
                "sex":"F","birth_year":1960,"phone":"%s","open_gaps":["GSD","BCS-E"],
                "outreach_opt_out":"%s","enrollment_status":"active"}]}
                """.formatted(snapshot, id, first, last, phone, optOut));
    }

    private void claim(String id, String code, String serviceDate) throws Exception {
        load("""
                {"data":[{"member_id":"%s","code":"%s","service_date":"%s",
                "received_date":"2026-12-23","note":"closes_gap"}]}
                """.formatted(id, code, serviceDate));
    }

    private void load(String json) throws Exception {
        loader.load(mapper.readTree(json));
        merger.mergeAll();
    }

    private UUID memberId(String sourceId) {
        return identities.findFirstByTenantIdAndSourceMemberId(TENANT, sourceId)
                .orElseThrow().getMemberId();
    }

    private Member golden(String sourceId) {
        return members.findByTenantIdAndId(TENANT, memberId(sourceId)).orElseThrow();
    }

    private CareGap gap(String sourceId, String measure) {
        return gaps.findByTenantIdAndMemberId(TENANT, memberId(sourceId)).stream()
                .filter(g -> measure.equals(g.getMeasure()))
                .findFirst().orElseThrow();
    }

    private long recordCount() {
        return records.findByTenantIdAndRecordTypeAndStatusOrderByEventTimeAscSourceMemberIdAscFingerprintAsc(
                TENANT, "MEMBER", "ACCEPTED").size();
    }
}
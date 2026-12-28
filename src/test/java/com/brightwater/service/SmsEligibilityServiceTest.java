package com.brightwater.service;

import com.brightwater.entity.CareGap;
import com.brightwater.entity.Member;
import com.brightwater.repository.CareGapRepository;
import com.brightwater.repository.MatchReviewRepository;
import com.brightwater.repository.MemberIdentityRepository;
import com.brightwater.repository.MemberRepository;
import com.brightwater.repository.SourceRecordRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SmsEligibilityServiceTest {

    private final UUID tenant = UUID.randomUUID();
    private final CareGapRepository gaps = mock(CareGapRepository.class);

    @Test
    void excludesOptedOutAndDeceased() {
        Member ok = member("5550000001", false, false);
        Member optedOut = member("5550000002", true, false);
        Member deceased = member("5550000003", false, true);
        MemberRepository members = mock(MemberRepository.class);
        when(members.findByTenantId(tenant)).thenReturn(List.of(ok, optedOut, deceased));

        var service = new SmsEligibilityService(members, gaps,
                mock(MatchReviewRepository.class), mock(SourceRecordRepository.class),
                mock(MemberIdentityRepository.class), tenant);

        assertEquals(List.of(ok), service.eligible());
    }

    private Member member(String phone, boolean optOut, boolean deceased) {
        Member m = new Member();
        m.setId(UUID.randomUUID());
        m.setPhone(phone);
        m.setDoNotContact(optOut);
        m.setDeceased(deceased);
        when(gaps.findByTenantIdAndMemberId(tenant, m.getId())).thenReturn(List.of(
                new CareGap(tenant, m.getId(), "GSD", 2026, "OPEN", null, "en", true)));
        return m;
    }
}
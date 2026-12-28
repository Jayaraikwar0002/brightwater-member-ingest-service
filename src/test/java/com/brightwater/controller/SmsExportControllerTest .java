package com.brightwater.controller;


import com.brightwater.entity.Member;
import com.brightwater.entity.SmsToken;
import com.brightwater.repository.AuditLogRepository;
import com.brightwater.repository.SmsTokenRepository;
import com.brightwater.service.SmsEligibilityService;
import org.junit.jupiter.api.Test;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SmsExportControllerTest {

    @Test
    void eachExportUsesNewTokenAndNoMemberId() {
        Member m = new Member();
        m.setId(UUID.randomUUID());
        m.setFirstName("Ana");
        m.setPhone("5550000001");
        SmsEligibilityService eligibility = mock(SmsEligibilityService.class);
        when(eligibility.eligible()).thenReturn(List.of(m));
        SmsTokenRepository tokens = mock(SmsTokenRepository.class);
        when(tokens.save(any(SmsToken.class))).thenAnswer(i -> i.getArgument(0));

        var controller = new SmsExportController(eligibility, tokens,
                mock(AuditLogRepository.class), UUID.randomUUID());
        Principal admin = () -> "admin";

        String first = controller.export(admin).getBody();
        String second = controller.export(admin).getBody();

        assertNotEquals(first, second);
        assertFalse(first.contains(m.getId().toString()));
    }
}
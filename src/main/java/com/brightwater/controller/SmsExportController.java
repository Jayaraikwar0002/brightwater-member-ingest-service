package com.brightwater.controller;

import com.brightwater.entity.AuditLog;
import com.brightwater.entity.Member;
import com.brightwater.entity.SmsToken;
import com.brightwater.repository.AuditLogRepository;
import com.brightwater.repository.SmsTokenRepository;
import com.brightwater.service.SmsEligibilityService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class SmsExportController {

    private final SmsEligibilityService eligibility;
    private final SmsTokenRepository tokens;
    private final AuditLogRepository auditLog;
    private final UUID tenantId;

    SmsExportController(SmsEligibilityService eligibility, SmsTokenRepository tokens,
                        AuditLogRepository auditLog,
                        @Value("${app.load.tenant-id}") UUID tenantId) {
        this.eligibility = eligibility;
        this.tokens = tokens;
        this.auditLog = auditLog;
        this.tenantId = tenantId;
    }

    @PostMapping("/sms-export")
    @Transactional
    public ResponseEntity<String> export(Principal principal) {
        if (principal == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        StringBuilder csv = new StringBuilder(
                "token,first_name,phone,preferred_language,template_code\n");
        for (Member m : eligibility.eligible()) {
            SmsToken t = tokens.save(new SmsToken(tenantId, m.getId()));
            csv.append(t.getToken()).append(',')
                    .append(safeName(m.getFirstName())).append(',')
                    .append("+1").append(m.getPhone()).append(',')
                    .append(language(m.getPreferredLanguage())).append(',')
                    .append("GENERIC_REMINDER\n");
            auditLog.save(new AuditLog(tenantId, principal.getName(), "SMS_EXPORT", m.getId()));
        }
        return ResponseEntity.ok()
                .header("Content-Type", "text/csv; charset=UTF-8")
                .header("Content-Disposition", "attachment; filename=sms-export.csv")
                .header("Cache-Control", "no-store")
                .body(csv.toString());
    }

    // Keeps letters, spaces, apostrophes and hyphens only, so a name cannot break the CSV
    private static String safeName(String name) {
        if (name == null) return "";
        return name.replaceAll("[^\\p{L}\\p{M} '-]", "").replaceFirst("^[^\\p{L}]+", "");
    }

    private static String language(String value) {
        String v = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        return v.startsWith("es") || v.startsWith("spanish") ? "es" : "en";
    }
}
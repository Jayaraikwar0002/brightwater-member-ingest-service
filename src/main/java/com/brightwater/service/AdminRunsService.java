package com.brightwater.service;

import com.brightwater.entity.IngestRun;
import com.brightwater.repository.IngestRunRepository;
import com.brightwater.repository.RejectRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class AdminRunsService {

    public record Reject(UUID recordId, String type, String reason) {
    }

    private final IngestRunRepository runs;
    private final RejectRepository rejects;
    private final UUID tenantId;

    public AdminRunsService(
            IngestRunRepository runs,
            RejectRepository rejects,
            @Value("${app.load.tenant-id}") UUID tenantId) {
        this.runs = runs;
        this.rejects = rejects;
        this.tenantId = tenantId;
    }

    public List<IngestRun> ingestRuns() {
        return runs.findTop50ByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    public List<Reject> rejected() {
        return rejects
                .findTop100ByTenantIdAndStatus(tenantId, "QUARANTINED")
                .stream()
                .map(r -> new Reject(
                        r.getId(),
                        r.getRecordType(),
                        r.getQuarantineReason()))
                .toList();
    }
}
package com.brightwater.controller;

import com.brightwater.entity.IngestRun;
import com.brightwater.repository.IngestRunRepository;
import com.brightwater.repository.RejectRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminRunsController {

    record Reject(UUID recordId, String type, String reason) {
    }

    private final IngestRunRepository runs;
    private final RejectRepository rejects;
    private final UUID tenantId;

    AdminRunsController(IngestRunRepository runs, RejectRepository rejects,
                        @Value("${app.load.tenant-id}") UUID tenantId) {
        this.runs = runs;
        this.rejects = rejects;
        this.tenantId = tenantId;
    }

    @GetMapping("/ingest-runs")
    public List<IngestRun> ingestRuns() {
        return runs.findTop50ByTenantIdOrderByCreatedAtDesc(tenantId);
    }

    @GetMapping("/rejects")
    public List<Reject> rejected() {
        return rejects.findTop100ByTenantIdAndStatus(tenantId, "QUARANTINED").stream()
                .map(r -> new Reject(r.getId(), r.getRecordType(), r.getQuarantineReason()))
                .toList();
    }

}

package com.brightwater.controller;

import com.brightwater.entity.IngestRun;
import com.brightwater.service.AdminRunsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminRunsController {

    private final AdminRunsService service;

    public AdminRunsController(AdminRunsService service) {
        this.service = service;
    }

    @GetMapping("/ingest-runs")
    public List<IngestRun> ingestRuns() {
        return service.ingestRuns();
    }

    @GetMapping("/rejects")
    public List<AdminRunsService.Reject> rejected() {
        return service.rejected();
    }
}
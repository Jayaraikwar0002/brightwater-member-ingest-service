package com.brightwater.controller;

import com.brightwater.dto.ApiResponse;
import com.brightwater.service.WorklistService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class WorklistController {

    private final WorklistService service;

    WorklistController(WorklistService service) {
        this.service = service;
    }

    @GetMapping("/worklist")
    public ResponseEntity<ApiResponse> worklist(
            @RequestParam("careManager") String careManager,
            @RequestParam(name = "measure", required = false) String measure,
            @RequestParam(name = "language", required = false) String language,
            @RequestParam(name = "limit", defaultValue = "22") int limit,
            HttpServletRequest request) {
        var items = service.getWorklist(careManager, measure, language, limit,
                request.isUserInRole("AGENT"));
        return ResponseEntity.ok(new ApiResponse(200, "Worklist fetched successfully", items));
    }
}
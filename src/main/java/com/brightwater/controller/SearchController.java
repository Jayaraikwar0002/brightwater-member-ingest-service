package com.brightwater.controller;

import com.brightwater.dto.ApiResponse;
import com.brightwater.service.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class SearchController {

    private final SearchService service;

    SearchController(SearchService service) {
        this.service = service;
    }

    @GetMapping("/members")
    public ResponseEntity<ApiResponse> search(
            @RequestParam(name = "careManager", required = false) String careManager,
            @RequestParam(name = "language", required = false) String language,
            @RequestParam(name = "gap", required = false) String gap,
            @RequestParam(name = "cursor", required = false) UUID cursor,
            @RequestParam(name = "limit", defaultValue = "20") int limit) {
        var result = service.search(careManager, language, gap, cursor, limit);
        return ResponseEntity.ok(new ApiResponse(200, "Members fetched successfully", result));
    }
}
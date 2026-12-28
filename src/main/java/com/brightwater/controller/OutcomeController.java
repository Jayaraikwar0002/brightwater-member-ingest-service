package com.brightwater.controller;

import com.brightwater.dto.ApiResponse;
import com.brightwater.dto.OutcomeRequest;
import com.brightwater.service.OutcomeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

@RestController
@RequestMapping("/api")
public class OutcomeController {

    private final OutcomeService service;

    OutcomeController(OutcomeService service) {
        this.service = service;
    }

    @PostMapping("/members/{id}/outcomes")
    public ResponseEntity<ApiResponse> log(@PathVariable("id") String id,
                                           @RequestBody OutcomeRequest body,
                                           Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        service.logOutcome(id, body.outcome(), principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse(201, "Outcome saved successfully", null));
    }
}
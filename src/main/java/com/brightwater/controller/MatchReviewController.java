package com.brightwater.controller;


import com.brightwater.service.MatchReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class MatchReviewController {

    private final MatchReviewService service;

    public MatchReviewController(MatchReviewService service) {
        this.service = service;
    }

    record Decision(String decision) {
    }

    @GetMapping("/match-reviews")
    public List<MatchReviewService.Review> pending() {
        return service.pending();
    }

    @PostMapping("/match-reviews/{id}/decision")
    public void decide(@PathVariable("id") UUID id, @RequestBody Decision body, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }

        service.decide(id, body.decision(), principal.getName());
    }
}
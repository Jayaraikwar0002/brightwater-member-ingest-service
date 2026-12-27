package com.brightwater.controller;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of(
                "service", "Brightwater Member Ingest Service",
                "health", "/actuator/health",
                "readiness", "/actuator/health/readiness",
                "documentation", "/swagger-ui.html"
        );
    }
}

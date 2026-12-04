package com.example.backendeduca;

import org.springframework.web.bind.annotation.*;

@RestController
public class HealthController {
    @GetMapping({"/api/v1/health", "/api/health"})
    public String health() { return "OK"; }
}

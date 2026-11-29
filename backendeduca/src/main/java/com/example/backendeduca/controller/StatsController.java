package com.example.backendeduca.controller;

import com.example.backendeduca.dto.StatsResponse;
import com.example.backendeduca.service.StatsService;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/stats")
@Tag(name = "Estadísticas", description = "Indicadores generales (ADMIN)")
public class StatsController {
    private final StatsService service;

    public StatsController(StatsService service) {
        this.service = service;
    }

    @GetMapping
    public StatsResponse obtener() {
        return service.obtener();
    }
}
package com.example.backendeduca.service;

import com.example.backendeduca.dto.StatsResponse;
import com.example.backendeduca.model.EstadoBoleta;
import com.example.backendeduca.repository.BoletaRepository;
import org.springframework.stereotype.Service;

@Service
public class StatsService {
    private static final int BASE_MATRICULAS = 3200;
    private final BoletaRepository boletas;

    public StatsService(BoletaRepository boletas) {
        this.boletas = boletas;
    }

    public StatsResponse obtener() {
        int total = BASE_MATRICULAS + (int) boletas.countByEstado(EstadoBoleta.PAGADA);
        return new StatsResponse(total, "92%", "24h");
    }
}
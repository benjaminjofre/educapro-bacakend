package com.example.academico;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final String nombre;

    public HealthController(@Value("${spring.application.name}") String nombre) {
        this.nombre = nombre;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("servicio", nombre, "estado", "UP");
    }
}

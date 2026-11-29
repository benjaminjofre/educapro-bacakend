package com.example.backendeduca.dto;

import jakarta.validation.constraints.*;

public record CursoRequest(
        String codigo,
        @NotBlank String nombre,
        @NotBlank String area,
        @NotBlank String duracion,
        @Min(1) int cuposSeccion,
        @Min(0) int totalAnual,
        @NotBlank String profesor,
        @Min(0) int precio,
        String img
) {}

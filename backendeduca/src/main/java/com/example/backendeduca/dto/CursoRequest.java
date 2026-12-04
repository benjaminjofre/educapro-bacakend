package com.example.backendeduca.dto;

import jakarta.validation.constraints.*;

/** Reglas del Anexo 1 para "Nuevo / Editar producto". */
public record CursoRequest(
        @Size(min = 3, max = 20, message = "el código debe tener entre 3 y 20 caracteres") String codigo,
        @NotBlank @Size(max = 100) String nombre,
        @Size(max = 500) String descripcion,
        @NotBlank(message = "la categoría es obligatoria") String area,
        @NotBlank String duracion,
        @Min(1) int cuposSeccion,
        @Min(0) int totalAnual,
        @NotBlank String profesor,
        @Min(0) int precio,
        @Min(0) Integer precioOferta,
        @Min(0) Integer stockCritico,
        String img
) {}

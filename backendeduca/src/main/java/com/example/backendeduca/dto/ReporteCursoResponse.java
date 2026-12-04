package com.example.backendeduca.dto;

/** Reporte académico por curso (director / coordinador / admin). Porcentajes de 0 a 100; null = sin datos. */
public record ReporteCursoResponse(String codigo, String nombre, String categoria, String profesor,
                                   Long profesorId, int inscritos, Double promedio,
                                   Double porcentajeAprobacion, Double porcentajeAsistencia) {}

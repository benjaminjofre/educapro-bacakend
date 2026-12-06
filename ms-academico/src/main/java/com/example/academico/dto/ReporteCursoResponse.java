package com.example.academico.dto;

public record ReporteCursoResponse(String codigo, String nombre, String categoria, String profesor,
                                   Long profesorId, int inscritos, Double promedio,
                                   Double porcentajeAprobacion, Double porcentajeAsistencia) {}

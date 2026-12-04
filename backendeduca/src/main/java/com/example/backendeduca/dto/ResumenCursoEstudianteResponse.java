package com.example.backendeduca.dto;

public record ResumenCursoEstudianteResponse(String cursoCodigo, String cursoNombre, String profesor,
                                             int calificaciones, Double promedio, Boolean aprobado,
                                             int clasesRegistradas, Double porcentajeAsistencia) {}

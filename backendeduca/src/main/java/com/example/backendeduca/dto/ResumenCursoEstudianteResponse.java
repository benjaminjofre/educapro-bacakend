package com.example.backendeduca.dto;

/** Progreso académico de un estudiante en un curso. promedio/asistencia son null si aún no hay registros. */
public record ResumenCursoEstudianteResponse(String cursoCodigo, String cursoNombre, String profesor,
                                             int calificaciones, Double promedio, Boolean aprobado,
                                             int clasesRegistradas, Double porcentajeAsistencia) {}

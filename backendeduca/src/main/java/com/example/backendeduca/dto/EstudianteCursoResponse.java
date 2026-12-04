package com.example.backendeduca.dto;

/** Estudiante matriculado en un curso, con su promedio y asistencia (vista del profesor). */
public record EstudianteCursoResponse(Long id, String run, String nombre, String email,
                                      Double promedio, Double porcentajeAsistencia) {}

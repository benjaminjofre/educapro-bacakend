package com.example.backendeduca.dto;

public record EstudianteCursoResponse(Long id, String run, String nombre, String email,
                                      Double promedio, Double porcentajeAsistencia) {}

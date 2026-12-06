package com.example.academico.dto;

public record EstudianteCursoResponse(Long id, String run, String nombre, String email,
                                      Double promedio, Double porcentajeAsistencia) {}

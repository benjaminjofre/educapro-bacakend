package com.example.backendeduca.dto;

import java.util.List;

public record ReporteGeneralResponse(int totalCursos, int cursosSinProfesor, int totalMatriculas,
                                     Double promedioGeneral, Double porcentajeAprobacion,
                                     Double porcentajeAsistencia, List<ReporteCursoResponse> cursos) {}

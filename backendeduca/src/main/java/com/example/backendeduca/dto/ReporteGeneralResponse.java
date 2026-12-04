package com.example.backendeduca.dto;

import java.util.List;

/** Reporte consolidado: reemplaza la consolidación manual en Excel. */
public record ReporteGeneralResponse(int totalCursos, int cursosSinProfesor, int totalMatriculas,
                                     Double promedioGeneral, Double porcentajeAprobacion,
                                     Double porcentajeAsistencia, List<ReporteCursoResponse> cursos) {}

package com.example.backendeduca.dto;

import com.example.backendeduca.model.Calificacion;
import java.time.LocalDate;

public record CalificacionResponse(Long id, String cursoCodigo, String cursoNombre, Long estudianteId,
                                   String estudianteNombre, String evaluacion, double nota, LocalDate fecha,
                                   String registradaPor) {
    public static CalificacionResponse de(Calificacion c) {
        return new CalificacionResponse(c.getId(), c.getCurso().getCodigo(), c.getCurso().getNombre(),
                c.getEstudiante().getId(), AcademicoNombres.completo(c.getEstudiante()), c.getEvaluacion(),
                c.getNota(), c.getFecha(),
                c.getRegistradaPor() != null ? AcademicoNombres.completo(c.getRegistradaPor()) : null);
    }
}

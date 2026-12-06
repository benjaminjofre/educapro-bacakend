package com.example.academico.dto;

import com.example.academico.model.Calificacion;
import java.time.LocalDate;

public record CalificacionResponse(Long id, String cursoCodigo, String cursoNombre, Long estudianteId,
                                   String estudianteNombre, String evaluacion, double nota, LocalDate fecha,
                                   String registradaPor) {
    public static CalificacionResponse de(Calificacion c, String cursoNombre, String estudianteNombre) {
        return new CalificacionResponse(c.getId(), c.getCursoCodigo(), cursoNombre, c.getEstudianteId(),
                estudianteNombre, c.getEvaluacion(), c.getNota(), c.getFecha(), c.getRegistradaPorNombre());
    }
}

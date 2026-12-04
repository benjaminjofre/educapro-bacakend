package com.example.backendeduca.dto;

import com.example.backendeduca.model.Asistencia;
import java.time.LocalDate;

public record AsistenciaResponse(Long id, String cursoCodigo, String cursoNombre, Long estudianteId,
                                 String estudianteNombre, LocalDate fecha, boolean presente) {
    public static AsistenciaResponse de(Asistencia a) {
        return new AsistenciaResponse(a.getId(), a.getCurso().getCodigo(), a.getCurso().getNombre(),
                a.getEstudiante().getId(), AcademicoNombres.completo(a.getEstudiante()), a.getFecha(),
                a.isPresente());
    }
}

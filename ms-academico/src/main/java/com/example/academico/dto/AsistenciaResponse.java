package com.example.academico.dto;

import com.example.academico.model.Asistencia;
import java.time.LocalDate;

public record AsistenciaResponse(Long id, String cursoCodigo, String cursoNombre, Long estudianteId,
                                 String estudianteNombre, LocalDate fecha, boolean presente) {
    public static AsistenciaResponse de(Asistencia a, String cursoNombre, String estudianteNombre) {
        return new AsistenciaResponse(a.getId(), a.getCursoCodigo(), cursoNombre, a.getEstudianteId(),
                estudianteNombre, a.getFecha(), a.isPresente());
    }
}

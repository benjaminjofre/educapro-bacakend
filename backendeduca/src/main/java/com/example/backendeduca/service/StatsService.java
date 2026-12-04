package com.example.backendeduca.service;

import com.example.backendeduca.dto.StatsResponse;
import com.example.backendeduca.model.EstadoBoleta;
import com.example.backendeduca.repository.BoletaRepository;
import com.example.backendeduca.repository.CursoRepository;
import com.example.backendeduca.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatsService {
    private static final int BASE_MATRICULAS = 3200;
    private final BoletaRepository boletas;
    private final UsuarioRepository usuarios;
    private final CursoRepository cursos;
    private final CursoService cursoService;
    private final AcademicoService academico;

    public StatsService(BoletaRepository boletas, UsuarioRepository usuarios,
                        CursoRepository cursos, CursoService cursoService, AcademicoService academico) {
        this.academico = academico;
        this.boletas = boletas;
        this.usuarios = usuarios;
        this.cursos = cursos;
        this.cursoService = cursoService;
    }

    @Transactional(readOnly = true)
    public StatsResponse obtener() {
        long pagadas = boletas.countByEstado(EstadoBoleta.PAGADA);
        return new StatsResponse(
                BASE_MATRICULAS + (int) pagadas, tasaAprobacion(), "24h",
                boletas.sumarTotalPorEstado(EstadoBoleta.PAGADA),
                pagadas,
                boletas.countByEstado(EstadoBoleta.PENDIENTE),
                boletas.countByEstado(EstadoBoleta.RECHAZADA),
                usuarios.count(),
                cursos.count(),
                cursoService.stockCritico().size());
    }

    /** Tasa de aprobación real (promedio >= 4.0) calculada desde las calificaciones. "N/D" si aún no hay notas. */
    private String tasaAprobacion() {
        Double tasa = academico.tasaAprobacionGlobal();
        if (tasa == null) return "N/D";
        return (tasa % 1 == 0 ? String.valueOf(tasa.intValue()) : String.valueOf(tasa)) + "%";
    }
}

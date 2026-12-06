package com.example.ventas.service;

import com.example.ventas.cliente.ServiciosCliente;
import com.example.ventas.dto.Remotos;
import com.example.ventas.dto.StatsResponse;
import com.example.ventas.model.EstadoBoleta;
import com.example.ventas.repository.BoletaRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatsService {
    private static final int BASE_MATRICULAS = 3200;
    private final BoletaRepository boletas;
    private final ServiciosCliente servicios;

    public StatsService(BoletaRepository boletas, ServiciosCliente servicios) {
        this.boletas = boletas;
        this.servicios = servicios;
    }

    @Transactional(readOnly = true)
    public StatsResponse obtener() {
        long pagadas = boletas.countByEstado(EstadoBoleta.PAGADA);
        List<Remotos.Curso> cursos = servicios.cursos();
        return new StatsResponse(
                BASE_MATRICULAS + (int) pagadas,
                formatearTasa(servicios.tasaAprobacion()),
                "24h",
                boletas.sumarTotalPorEstado(EstadoBoleta.PAGADA),
                pagadas,
                boletas.countByEstado(EstadoBoleta.PENDIENTE),
                boletas.countByEstado(EstadoBoleta.RECHAZADA),
                servicios.totalUsuarios(),
                cursos.size(),
                cursos.stream().filter(Remotos.Curso::critico).count());
    }

    static String formatearTasa(Double tasa) {
        if (tasa == null) return "N/D";
        return (tasa % 1 == 0 ? String.valueOf(tasa.intValue()) : String.valueOf(tasa)) + "%";
    }
}

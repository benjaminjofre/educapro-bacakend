package com.example.ventas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.example.ventas.cliente.ServiciosCliente;
import com.example.ventas.dto.Remotos;
import com.example.ventas.dto.StatsResponse;
import com.example.ventas.model.EstadoBoleta;
import com.example.ventas.repository.BoletaRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {
    @Mock BoletaRepository boletas;
    @Mock ServiciosCliente servicios;
    @InjectMocks StatsService service;

    @Test
    void obtener_combinaDatosPropiosYDeLosOtrosMicroservicios() {
        when(boletas.countByEstado(EstadoBoleta.PAGADA)).thenReturn(4L);
        when(boletas.countByEstado(EstadoBoleta.PENDIENTE)).thenReturn(2L);
        when(boletas.countByEstado(EstadoBoleta.RECHAZADA)).thenReturn(1L);
        when(boletas.sumarTotalPorEstado(EstadoBoleta.PAGADA)).thenReturn(900000L);
        when(servicios.cursos()).thenReturn(List.of(
                new Remotos.Curso("CRS001", "A", 1, 5, true), new Remotos.Curso("CRS002", "B", 1, 50, false)));
        when(servicios.totalUsuarios()).thenReturn(12L);
        when(servicios.tasaAprobacion()).thenReturn(87.5);

        StatsResponse r = service.obtener();

        assertEquals(3204, r.totalMatriculas());
        assertEquals("87.5%", r.tasaAprobacion());
        assertEquals(900000L, r.ventasTotales());
        assertEquals(12L, r.totalUsuarios());
        assertEquals(2L, r.totalCursos());
        assertEquals(1L, r.cursosStockCritico());
    }

    @Test
    void formatearTasa_sinCalificaciones_esND() {
        assertEquals("N/D", StatsService.formatearTasa(null));
        assertEquals("100%", StatsService.formatearTasa(100.0));
    }
}

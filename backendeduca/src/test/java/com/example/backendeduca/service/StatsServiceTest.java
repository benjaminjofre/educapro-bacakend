package com.example.backendeduca.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.example.backendeduca.dto.StatsResponse;
import com.example.backendeduca.dto.StockResponse;
import com.example.backendeduca.model.EstadoBoleta;
import com.example.backendeduca.repository.BoletaRepository;
import com.example.backendeduca.repository.CursoRepository;
import com.example.backendeduca.repository.UsuarioRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock BoletaRepository boletas;
    @Mock UsuarioRepository usuarios;
    @Mock CursoRepository cursos;
    @Mock CursoService cursoService;
    @Mock AcademicoService academico;
    @InjectMocks StatsService service;

    @Test
    void obtener_calculaIndicadoresDesdeLaBaseDeDatos() {
        when(boletas.countByEstado(EstadoBoleta.PAGADA)).thenReturn(5L);
        when(boletas.countByEstado(EstadoBoleta.PENDIENTE)).thenReturn(2L);
        when(boletas.countByEstado(EstadoBoleta.RECHAZADA)).thenReturn(1L);
        when(boletas.sumarTotalPorEstado(EstadoBoleta.PAGADA)).thenReturn(1_000_000L);
        when(usuarios.count()).thenReturn(7L);
        when(cursos.count()).thenReturn(4L);
        when(cursoService.stockCritico()).thenReturn(
                List.of(new StockResponse("CRS001", "X", 10, 9, 1, 2, true)));

        when(academico.tasaAprobacionGlobal()).thenReturn(75.0);

        StatsResponse r = service.obtener();

        assertEquals("75%", r.tasaAprobacion());
        assertEquals(3205, r.totalMatriculas());
        assertEquals(1_000_000L, r.ventasTotales());
        assertEquals(5, r.boletasPagadas());
        assertEquals(2, r.boletasPendientes());
        assertEquals(1, r.boletasRechazadas());
        assertEquals(7, r.totalUsuarios());
        assertEquals(4, r.totalCursos());
        assertEquals(1, r.cursosStockCritico());
    }

    @Test
    void obtener_sinCalificaciones_tasaDeAprobacionNoDisponible() {
        when(academico.tasaAprobacionGlobal()).thenReturn(null);

        assertEquals("N/D", service.obtener().tasaAprobacion());
    }
}

package com.example.backendeduca.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.example.backendeduca.dto.StatsResponse;
import com.example.backendeduca.model.EstadoBoleta;
import com.example.backendeduca.repository.BoletaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock BoletaRepository boletas;
    @InjectMocks StatsService service;

    @Test
    void obtener_sumaLasBoletasPagadasALaBaseDe3200() {
        when(boletas.countByEstado(EstadoBoleta.PAGADA)).thenReturn(5L);

        StatsResponse r = service.obtener();

        assertEquals(3205, r.totalMatriculas());
        assertEquals("92%", r.tasaAprobacion());
    }
}
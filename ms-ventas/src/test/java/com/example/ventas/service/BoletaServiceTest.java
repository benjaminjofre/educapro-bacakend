package com.example.ventas.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.ventas.cliente.ServiciosCliente;
import com.example.ventas.dto.BoletaResponse;
import com.example.ventas.dto.CompraRequest;
import com.example.ventas.dto.Remotos;
import com.example.ventas.model.Boleta;
import com.example.ventas.model.DetalleBoleta;
import com.example.ventas.model.EstadoBoleta;
import com.example.ventas.repository.BoletaRepository;
import com.example.ventas.repository.DetalleBoletaRepository;
import com.example.ventas.security.UsuarioActual;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class BoletaServiceTest {
    @Mock BoletaRepository boletas;
    @Mock DetalleBoletaRepository detalles;
    @Mock ServiciosCliente servicios;
    @InjectMocks BoletaService service;

    private final UsuarioActual alumno = new UsuarioActual(3L, "ana@duoc.cl", "ESTUDIANTE", "Ana Pérez");
    private final UsuarioActual otro = new UsuarioActual(9L, "otro@duoc.cl", "ESTUDIANTE", "Otro");
    private final UsuarioActual admin = new UsuarioActual(1L, "admin@educapro.cl", "ADMIN", "Admin");

    private CompraRequest compra(CompraRequest.Item... items) {
        return new CompraRequest("Ana", "Pérez", "ANA@duoc.cl", "912345678", "Av. 1", "RM", "Santiago", null,
                List.of(items));
    }

    private Boleta pendiente(Long usuarioId) {
        Boleta b = new Boleta();
        b.setUsuarioId(usuarioId);
        b.agregarDetalle(new DetalleBoleta("CRS001", "Java", 1000, 2));
        return b;
    }

    private static void assertEstado(HttpStatus esperado, ResponseStatusException ex) {
        assertEquals(esperado.value(), ex.getStatusCode().value());
    }

    @Test
    void comprar_agrupaItemsUsaPrecioVigenteYTomaElRunDelServicioDeUsuarios() {
        when(servicios.usuario(3L)).thenReturn(new Remotos.Usuario(3L, "20000003K", "ana@duoc.cl", "Ana Pérez"));
        when(servicios.curso("CRS003")).thenReturn(new Remotos.Curso("CRS003", "Marketing", 160000, 50, false));
        when(boletas.save(any(Boleta.class))).thenAnswer(i -> i.getArgument(0));

        BoletaResponse r = service.comprar(alumno, compra(
                new CompraRequest.Item("CRS003", 1), new CompraRequest.Item("CRS003", 2)));

        assertEquals("PENDIENTE", r.estado());
        assertEquals(480000, r.total());
        assertEquals(1, r.detalles().size());
        assertEquals(3, r.detalles().get(0).cantidad());
        assertEquals("20000003K", r.rut());
        assertEquals("ana@duoc.cl", r.email());
    }

    @Test
    void comprar_masQueLoDisponible_lanza409() {
        when(servicios.usuario(3L)).thenReturn(new Remotos.Usuario(3L, "20000003K", "ana@duoc.cl", "Ana"));
        when(servicios.curso("CRS004")).thenReturn(new Remotos.Curso("CRS004", "Electrónica", 1000, 1, true));

        assertEstado(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.comprar(alumno, compra(new CompraRequest.Item("CRS004", 2)))));
        verify(boletas, never()).save(any());
    }

    @Test
    void pagarBoleta_descuentaStockEnCatalogoYQuedaPagada() {
        Boleta b = pendiente(3L);
        when(boletas.findById(10L)).thenReturn(Optional.of(b));
        when(boletas.save(any(Boleta.class))).thenAnswer(i -> i.getArgument(0));

        BoletaResponse r = service.pagarBoleta(10L, alumno);

        assertTrue(r.pagado());
        verify(servicios).descontarStock(argThat(p -> p.items().size() == 1
                && p.items().get(0).codigo().equals("CRS001") && p.items().get(0).cantidad() == 2));
    }

    @Test
    void pagarBoleta_sinCuposEnCatalogo_quedaRechazadaConMotivo() {
        Boleta b = pendiente(3L);
        when(boletas.findById(10L)).thenReturn(Optional.of(b));
        when(boletas.save(any(Boleta.class))).thenAnswer(i -> i.getArgument(0));
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Sin cupos suficientes para CRS001"))
                .when(servicios).descontarStock(any());

        BoletaResponse r = service.pagarBoleta(10L, alumno);

        assertEquals("RECHAZADA", r.estado());
        assertEquals("Sin cupos suficientes para CRS001", r.motivoRechazo());
    }

    @Test
    void pagarBoleta_catalogoCaido_noCambiaElEstado() {
        Boleta b = pendiente(3L);
        when(boletas.findById(10L)).thenReturn(Optional.of(b));
        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "caído"))
                .when(servicios).descontarStock(any());

        assertEstado(HttpStatus.SERVICE_UNAVAILABLE,
                assertThrows(ResponseStatusException.class, () -> service.pagarBoleta(10L, alumno)));
        assertEquals(EstadoBoleta.PENDIENTE, b.getEstado());
        verify(boletas, never()).save(any());
    }

    @Test
    void pagarBoleta_ajena_lanza403_peroAdminPuede() {
        when(boletas.findById(10L)).thenReturn(Optional.of(pendiente(3L)));
        assertEstado(HttpStatus.FORBIDDEN,
                assertThrows(ResponseStatusException.class, () -> service.pagarBoleta(10L, otro)));

        when(boletas.save(any(Boleta.class))).thenAnswer(i -> i.getArgument(0));
        assertTrue(service.pagarBoleta(10L, admin).pagado());
    }

    @Test
    void pagarBoleta_yaProcesada_lanza409() {
        Boleta b = pendiente(3L);
        b.setEstado(EstadoBoleta.PAGADA);
        when(boletas.findById(10L)).thenReturn(Optional.of(b));

        assertEstado(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> service.pagarBoleta(10L, alumno)));
        verify(servicios, never()).descontarStock(any());
    }

    @Test
    void extraerCodigo_tomaLaPrimeraPalabra() {
        assertEquals("CRS001", BoletaService.extraerCodigo(" CRS001 - Fundamentos "));
        assertEquals("CRS002", BoletaService.extraerCodigo("CRS002"));
    }
}

package com.example.catalogo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.catalogo.cliente.ServiciosCliente;
import com.example.catalogo.dto.CursoRequest;
import com.example.catalogo.dto.DescuentoStockRequest;
import com.example.catalogo.dto.StockResponse;
import com.example.catalogo.dto.UsuarioRemoto;
import com.example.catalogo.model.Categoria;
import com.example.catalogo.model.Curso;
import com.example.catalogo.repository.CategoriaRepository;
import com.example.catalogo.repository.CursoRepository;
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
class CursoServiceTest {
    @Mock CursoRepository repo;
    @Mock CategoriaRepository categorias;
    @Mock ServiciosCliente servicios;
    @InjectMocks CursoService service;

    private final Categoria tec = new Categoria("Tecnología");

    private CursoRequest req(String codigo, Integer oferta) {
        return new CursoRequest(codigo, "Java", "desc", "Tecnología", "40 horas", 25, 100, "Juan", 200000,
                oferta, 10, "");
    }

    private Curso curso(String codigo, int total, int vendidos, Integer critico) {
        Curso c = new Curso(codigo, "Curso " + codigo, tec, "10 horas", 10, total, "Prof", 1000, "");
        c.setVendidos(vendidos);
        c.setStockCritico(critico);
        return c;
    }

    private static void assertEstado(HttpStatus esperado, ResponseStatusException ex) {
        assertEquals(esperado.value(), ex.getStatusCode().value());
    }

    @Test
    void crear_sinCodigo_lanza400() {
        assertEstado(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.crear(req(" ", null))));
    }

    @Test
    void crear_codigoExistente_lanza409() {
        when(repo.existsById("CRS001")).thenReturn(true);
        assertEstado(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> service.crear(req("CRS001", null))));
    }

    @Test
    void crear_precioOfertaMayorOIgualAlPrecio_lanza400() {
        when(repo.existsById("NEW01")).thenReturn(false);
        assertEstado(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.crear(req("NEW01", 200000))));
        verify(repo, never()).save(any());
    }

    @Test
    void crear_categoriaNueva_laCreaYGuardaOfertaYStockCritico() {
        when(repo.existsById("NEW01")).thenReturn(false);
        when(categorias.findByNombre("Tecnología")).thenReturn(Optional.empty());
        when(categorias.save(any(Categoria.class))).thenAnswer(i -> i.getArgument(0));
        when(repo.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        Curso c = service.crear(req("NEW01", 150000));

        assertEquals("Tecnología", c.getArea());
        assertTrue(c.isEnOferta());
        assertEquals(150000, c.getPrecioVigente());
        assertEquals(10, c.getStockCritico());
        assertEquals(100, c.getDisponible());
    }

    @Test
    void actualizar_conservaProfesorAsignadoYCuposVendidos() {
        Curso actual = curso("CRS001", 100, 7, 10);
        actual.setProfesorId(4L);
        actual.setProfesorEmail("profe@duoc.cl");
        actual.setProfesor("Juan López");
        when(repo.findById("CRS001")).thenReturn(Optional.of(actual));
        when(categorias.findByNombre("Tecnología")).thenReturn(Optional.of(tec));
        when(repo.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        Curso c = service.actualizar("CRS001", req("OTRO", null));

        assertEquals("CRS001", c.getCodigo());
        assertEquals(4L, c.getProfesorId());
        assertEquals("Juan López", c.getProfesor());
        assertEquals(7, c.getVendidos());
    }

    @Test
    void eliminar_conVentasEnOtroServicio_lanza409() {
        when(repo.findById("CRS001")).thenReturn(Optional.of(curso("CRS001", 100, 0, null)));
        when(servicios.tieneVentas("CRS001")).thenReturn(true);

        assertEstado(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> service.eliminar("CRS001")));
        verify(repo, never()).delete(any());
    }

    @Test
    void eliminar_sinVentas_borra() {
        Curso c = curso("CRS001", 100, 0, null);
        when(repo.findById("CRS001")).thenReturn(Optional.of(c));
        when(servicios.tieneVentas("CRS001")).thenReturn(false);

        service.eliminar("CRS001");

        verify(repo).delete(c);
    }

    @Test
    void descontarStock_agrupaItemsRepetidosYSumaVendidos() {
        Curso c = curso("CRS001", 10, 2, null);
        when(repo.bloquear("CRS001")).thenReturn(Optional.of(c));

        service.descontarStock(new DescuentoStockRequest(List.of(
                new DescuentoStockRequest.Item("CRS001", 3), new DescuentoStockRequest.Item("CRS001", 1))));

        assertEquals(6, c.getVendidos());
        assertEquals(4, c.getDisponible());
    }

    @Test
    void descontarStock_sinCupos_lanza409YNoDescuentaNada() {
        Curso a = curso("CRS001", 10, 0, null);
        Curso b = curso("CRS002", 1, 1, null);
        when(repo.bloquear("CRS001")).thenReturn(Optional.of(a));
        when(repo.bloquear("CRS002")).thenReturn(Optional.of(b));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.descontarStock(new DescuentoStockRequest(List.of(
                        new DescuentoStockRequest.Item("CRS001", 1), new DescuentoStockRequest.Item("CRS002", 1)))));

        assertEstado(HttpStatus.CONFLICT, ex);
        assertTrue(ex.getReason().contains("CRS002"));
    }

    @Test
    void asignarProfesor_consultaAlServicioDeUsuarios() {
        Curso c = curso("CRS005", 10, 0, null);
        when(repo.findById("CRS005")).thenReturn(Optional.of(c));
        when(servicios.usuario(4L)).thenReturn(new UsuarioRemoto(4L, "profe@duoc.cl", "PROFESOR", "Juan López"));
        when(repo.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        Curso r = service.asignarProfesor("CRS005", 4L);

        assertEquals(4L, r.getProfesorId());
        assertEquals("profe@duoc.cl", r.getProfesorEmail());
        assertEquals("Juan López", r.getProfesor());
    }

    @Test
    void asignarProfesor_usuarioSinRolProfesor_lanza400() {
        when(repo.findById("CRS005")).thenReturn(Optional.of(curso("CRS005", 10, 0, null)));
        when(servicios.usuario(3L)).thenReturn(new UsuarioRemoto(3L, "alumno@duoc.cl", "ESTUDIANTE", "Ana"));

        assertEstado(HttpStatus.BAD_REQUEST,
                assertThrows(ResponseStatusException.class, () -> service.asignarProfesor("CRS005", 3L)));
        verify(repo, never()).save(any());
    }

    @Test
    void stockCritico_devuelveSoloLosCursosBajoElUmbral() {
        when(repo.findAllByOrderByCodigoAsc()).thenReturn(List.of(
                curso("CRS001", 500, 495, 10), curso("CRS002", 500, 10, 10), curso("CRS003", 500, 500, null)));

        List<StockResponse> criticos = service.stockCritico();

        assertEquals(1, criticos.size());
        assertEquals("CRS001", criticos.get(0).codigo());
        assertEquals(5, criticos.get(0).disponible());
    }
}

package com.example.backendeduca.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.backendeduca.dto.CursoRequest;
import com.example.backendeduca.model.Categoria;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.repository.CategoriaRepository;
import com.example.backendeduca.repository.CursoRepository;
import com.example.backendeduca.repository.DetalleBoletaRepository;
import com.example.backendeduca.dto.StockResponse;
import com.example.backendeduca.model.EstadoBoleta;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class CursoServiceTest {

    @Mock CursoRepository repo;
    @Mock CategoriaRepository categorias;
    @Mock DetalleBoletaRepository detalles;
    @InjectMocks CursoService service;

    private CursoRequest req(String codigo) {
        return req(codigo, null, null);
    }

    private CursoRequest req(String codigo, Integer precioOferta, Integer stockCritico) {
        return new CursoRequest(codigo, "Python", "Curso de Python", "Tecnologia", "40 horas", 25, 500,
                "Juan", 260000, precioOferta, stockCritico, "");
    }

    private Curso curso(String codigo) {
        return new Curso(codigo, "Curso " + codigo, new Categoria("Tecnologia"),
                "40 horas", 25, 500, "Juan", 260000, "");
    }

    private void assertEstado(HttpStatus esperado, ResponseStatusException ex) {
        assertEquals(esperado.value(), ex.getStatusCode().value());
    }

    @Test
    void crear_sinCodigo_lanza400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(req("  ")));
        assertEstado(HttpStatus.BAD_REQUEST, ex);
        verify(repo, never()).save(any());
    }

    @Test
    void crear_codigoExistente_lanza409() {
        when(repo.existsById("CRS001")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(req("CRS001")));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(repo, never()).save(any());
    }

    @Test
    void crear_categoriaNueva_laCreaYGuardaElCurso() {
        when(categorias.findByNombre("Tecnologia")).thenReturn(Optional.empty());
        when(categorias.save(any(Categoria.class))).thenAnswer(i -> i.getArgument(0));
        when(repo.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        Curso creado = service.crear(req("CRS010"));

        assertEquals("CRS010", creado.getCodigo());
        assertEquals("Tecnologia", creado.getArea());
        verify(categorias).save(any(Categoria.class));
    }

    @Test
    void crear_categoriaExistente_laReutiliza() {
        when(categorias.findByNombre("Tecnologia")).thenReturn(Optional.of(new Categoria("Tecnologia")));
        when(repo.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        service.crear(req("CRS011"));

        verify(categorias, never()).save(any());
    }

    @Test
    void buscar_inexistente_lanza404() {
        when(repo.findById("NOPE")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.buscar("NOPE"));

        assertEstado(HttpStatus.NOT_FOUND, ex);
    }

    @Test
    void actualizar_inexistente_lanza404() {
        when(repo.findById("NOPE")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizar("NOPE", req("NOPE")));

        assertEstado(HttpStatus.NOT_FOUND, ex);
        verify(repo, never()).save(any());
    }

    @Test
    void actualizar_existente_conservaElCodigoDeLaUrl() {
        when(repo.findById("CRS001")).thenReturn(Optional.of(curso("CRS001")));
        when(categorias.findByNombre("Tecnologia")).thenReturn(Optional.of(new Categoria("Tecnologia")));
        when(repo.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        Curso actualizado = service.actualizar("CRS001", req("OTRO-CODIGO"));

        assertEquals("CRS001", actualizado.getCodigo());   // manda el código de la URL
        assertEquals("Python", actualizado.getNombre());
    }

    @Test
    void eliminar_existente_borraYHaceFlush() {
        when(repo.findById("CRS001")).thenReturn(Optional.of(curso("CRS001")));

        service.eliminar("CRS001");

        verify(repo).deleteById("CRS001");
        verify(repo).flush();
    }

    @Test
    void eliminar_conBoletasAsociadas_lanza409() {
        when(repo.findById("CRS001")).thenReturn(Optional.of(curso("CRS001")));
        doThrow(new DataIntegrityViolationException("fk")).when(repo).deleteById("CRS001");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar("CRS001"));

        assertEstado(HttpStatus.CONFLICT, ex);
    }

    // ---------- ofertas y stock crítico ----------

    @Test
    void crear_precioOfertaMayorOIgualAlPrecio_lanza400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(req("CRS020", 260000, null)));

        assertEstado(HttpStatus.BAD_REQUEST, ex);
        verify(repo, never()).save(any());
    }

    @Test
    void crear_conOfertaYStockCritico_guardaLosCampos() {
        when(categorias.findByNombre("Tecnologia")).thenReturn(Optional.of(new Categoria("Tecnologia")));
        when(repo.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        Curso c = service.crear(req("CRS021", 200000, 5));

        assertTrue(c.isEnOferta());
        assertEquals(200000, c.getPrecioVigente());
        assertEquals(5, c.getStockCritico());
        assertEquals("Curso de Python", c.getDescripcion());
    }

    @Test
    void stockCritico_devuelveSoloLosCursosBajoElUmbral() {
        Curso bajo = curso("CRS001");      // totalAnual 500
        bajo.setStockCritico(10);
        Curso normal = curso("CRS002");
        normal.setStockCritico(10);
        Curso sinUmbral = curso("CRS003");
        when(repo.findAllByOrderByCodigoAsc()).thenReturn(List.of(bajo, normal, sinUmbral));
        when(detalles.sumarCantidad("CRS001", EstadoBoleta.PAGADA)).thenReturn(495L);
        when(detalles.sumarCantidad("CRS002", EstadoBoleta.PAGADA)).thenReturn(10L);
        when(detalles.sumarCantidad("CRS003", EstadoBoleta.PAGADA)).thenReturn(500L);

        List<StockResponse> criticos = service.stockCritico();

        assertEquals(1, criticos.size());
        assertEquals("CRS001", criticos.get(0).codigo());
        assertEquals(5, criticos.get(0).disponible());
    }

    @Test
    void listar_porCategoria_filtra() {
        when(repo.findByCategoriaNombreIgnoreCaseOrderByCodigoAsc("Diseño")).thenReturn(List.of(curso("CRS002")));

        assertEquals(1, service.listar("Diseño").size());
        verify(repo, never()).findAllByOrderByCodigoAsc();
    }
}

package com.example.backendeduca.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.backendeduca.dto.CursoRequest;
import com.example.backendeduca.model.Categoria;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.repository.CategoriaRepository;
import com.example.backendeduca.repository.CursoRepository;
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
    @InjectMocks CursoService service;

    private CursoRequest req(String codigo) {
        return new CursoRequest(codigo, "Python", "Tecnologia", "40 horas", 25, 500, "Juan", 260000, "");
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
}
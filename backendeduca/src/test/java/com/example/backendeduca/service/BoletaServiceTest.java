package com.example.backendeduca.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.backendeduca.dto.BoletaResponse;
import com.example.backendeduca.dto.InscripcionRequest;
import com.example.backendeduca.model.*;
import com.example.backendeduca.repository.*;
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

    private static final String RUT = "12.345.678-9";
    private static final String EMAIL = "estudiante@educapro.cl";

    @Mock BoletaRepository boletas;
    @Mock DetalleBoletaRepository detalles;
    @Mock CursoRepository cursos;
    @Mock UsuarioRepository usuarios;
    @InjectMocks BoletaService service;

    private Curso curso(String codigo, int precio, int cuposAnuales) {
        return new Curso(codigo, "Curso " + codigo, new Categoria("Tecnologia"),
                "40 horas", 25, cuposAnuales, "Profe", precio, "");
    }

    private Usuario usuario(String email) {
        Usuario u = new Usuario();
        u.setNombre("Test");
        u.setEmail(email);
        u.setRol(Rol.ESTUDIANTE);
        return u;
    }

    private InscripcionRequest req(String curso) {
        return new InscripcionRequest("Juan Perez", RUT, "juan@correo.cl", "+56912345678", curso);
    }

    private Boleta boletaPendiente(Usuario u, Curso c) {
        Boleta b = new Boleta();
        b.setRutAlumno(RUT);
        b.setUsuario(u);
        b.agregarDetalle(new DetalleBoleta(c, 1));
        b.setTotal(c.getPrecio());
        return b;
    }

    private void assertEstado(HttpStatus esperado, ResponseStatusException ex) {
        assertEquals(esperado.value(), ex.getStatusCode().value());
    }

    // ---------- inscribir ----------

    @Test
    void inscribir_ok_generaBoletaPendienteConElTotalDelCurso() {
        when(usuarios.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(EMAIL)));
        when(cursos.findById("CRS001")).thenReturn(Optional.of(curso("CRS001", 250000, 850)));
        when(detalles.existsByProductoCodigoAndBoletaRutAlumnoAndBoletaEstado("CRS001", RUT, EstadoBoleta.PAGADA))
                .thenReturn(false);
        when(detalles.countByProductoCodigoAndBoletaEstado("CRS001", EstadoBoleta.PAGADA)).thenReturn(10L);
        when(boletas.findFirstByRutAlumnoAndEstadoOrderByIdDesc(RUT, EstadoBoleta.PENDIENTE))
                .thenReturn(Optional.empty());
        when(boletas.save(any(Boleta.class))).thenAnswer(i -> i.getArgument(0));

        BoletaResponse r = service.inscribir(EMAIL, req("CRS001 - Fundamentos de Programacion"));

        assertEquals("PENDIENTE", r.estado());
        assertFalse(r.pagado());
        assertEquals(250000, r.total());
        assertEquals(1, r.detalles().size());
        assertEquals("CRS001", r.detalles().get(0).codigo());
    }

    @Test
    void inscribir_cursoInexistente_lanza404() {
        when(usuarios.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(EMAIL)));
        when(cursos.findById("CRS999")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.inscribir(EMAIL, req("CRS999")));

        assertEstado(HttpStatus.NOT_FOUND, ex);
        verify(boletas, never()).save(any());
    }

    @Test
    void inscribir_rutYaMatriculadoEnElCurso_lanza409() {
        when(usuarios.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(EMAIL)));
        when(cursos.findById("CRS001")).thenReturn(Optional.of(curso("CRS001", 250000, 850)));
        when(detalles.existsByProductoCodigoAndBoletaRutAlumnoAndBoletaEstado("CRS001", RUT, EstadoBoleta.PAGADA))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.inscribir(EMAIL, req("CRS001")));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(boletas, never()).save(any());
    }

    @Test
    void inscribir_sinCuposDisponibles_lanza409() {
        when(usuarios.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(EMAIL)));
        when(cursos.findById("CRS001")).thenReturn(Optional.of(curso("CRS001", 250000, 2)));
        when(detalles.existsByProductoCodigoAndBoletaRutAlumnoAndBoletaEstado("CRS001", RUT, EstadoBoleta.PAGADA))
                .thenReturn(false);
        when(detalles.countByProductoCodigoAndBoletaEstado("CRS001", EstadoBoleta.PAGADA)).thenReturn(2L);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.inscribir(EMAIL, req("CRS001")));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(boletas, never()).save(any());
    }

    // ---------- pagar ----------

    @Test
    void pagar_ok_cambiaElEstadoAPagada() {
        Usuario u = usuario(EMAIL);
        Curso c = curso("CRS001", 250000, 850);
        when(boletas.findFirstByRutAlumnoAndEstadoOrderByIdDesc(RUT, EstadoBoleta.PENDIENTE))
                .thenReturn(Optional.of(boletaPendiente(u, c)));
        when(detalles.countByProductoCodigoAndBoletaEstado("CRS001", EstadoBoleta.PAGADA)).thenReturn(0L);
        when(boletas.save(any(Boleta.class))).thenAnswer(i -> i.getArgument(0));

        BoletaResponse r = service.pagar(RUT, EMAIL, false);

        assertEquals("PAGADA", r.estado());
        assertTrue(r.pagado());
    }

    @Test
    void pagar_sinInscripcionPendiente_lanza404() {
        when(boletas.findFirstByRutAlumnoAndEstadoOrderByIdDesc(RUT, EstadoBoleta.PENDIENTE))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.pagar(RUT, EMAIL, false));

        assertEstado(HttpStatus.NOT_FOUND, ex);
    }

    @Test
    void pagar_boletaDeOtroUsuario_lanza403() {
        Usuario duenio = usuario("otro@educapro.cl");
        when(boletas.findFirstByRutAlumnoAndEstadoOrderByIdDesc(RUT, EstadoBoleta.PENDIENTE))
                .thenReturn(Optional.of(boletaPendiente(duenio, curso("CRS001", 250000, 850))));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.pagar(RUT, EMAIL, false));

        assertEstado(HttpStatus.FORBIDDEN, ex);
        verify(boletas, never()).save(any());
    }

    @Test
    void pagar_comoAdmin_puedePagarBoletaDeOtroUsuario() {
        Usuario duenio = usuario("otro@educapro.cl");
        when(boletas.findFirstByRutAlumnoAndEstadoOrderByIdDesc(RUT, EstadoBoleta.PENDIENTE))
                .thenReturn(Optional.of(boletaPendiente(duenio, curso("CRS001", 250000, 850))));
        when(detalles.countByProductoCodigoAndBoletaEstado("CRS001", EstadoBoleta.PAGADA)).thenReturn(0L);
        when(boletas.save(any(Boleta.class))).thenAnswer(i -> i.getArgument(0));

        BoletaResponse r = service.pagar(RUT, "admin@educapro.cl", true);

        assertEquals("PAGADA", r.estado());
    }

    @Test
    void pagar_sinCuposAlMomentoDePagar_lanza409() {
        Usuario u = usuario(EMAIL);
        when(boletas.findFirstByRutAlumnoAndEstadoOrderByIdDesc(RUT, EstadoBoleta.PENDIENTE))
                .thenReturn(Optional.of(boletaPendiente(u, curso("CRS001", 250000, 1))));
        when(detalles.countByProductoCodigoAndBoletaEstado("CRS001", EstadoBoleta.PAGADA)).thenReturn(1L);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.pagar(RUT, EMAIL, false));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(boletas, never()).save(any());
    }

    // ---------- consultas y utilidades ----------

    @Test
    void buscar_boletaInexistente_lanza404() {
        when(boletas.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.buscar(99L));

        assertEstado(HttpStatus.NOT_FOUND, ex);
    }

    @Test
    void extraerCodigo_obtieneElCodigoAntesDelPrimerEspacio() {
        assertEquals("CRS001", BoletaService.extraerCodigo("CRS001 - Fundamentos de Programacion"));
        assertEquals("CRS002", BoletaService.extraerCodigo("CRS002"));
        assertEquals("CRS003", BoletaService.extraerCodigo("  CRS003 - Marketing  "));
    }
}
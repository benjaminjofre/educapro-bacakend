package com.example.backendeduca.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.backendeduca.dto.*;
import com.example.backendeduca.model.*;
import com.example.backendeduca.repository.*;
import com.example.backendeduca.service.AcademicoService.Actor;
import java.time.LocalDate;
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
class AcademicoServiceTest {

    @Mock CursoRepository cursos;
    @Mock UsuarioRepository usuarios;
    @Mock DetalleBoletaRepository detalles;
    @Mock CalificacionRepository calificaciones;
    @Mock AsistenciaRepository asistencias;
    @InjectMocks AcademicoService service;

    private static final Actor PROFE = new Actor("profe@duoc.cl", Rol.PROFESOR);
    private static final Actor OTRO_PROFE = new Actor("otro@duoc.cl", Rol.PROFESOR);
    private static final Actor DIRECTOR = new Actor("dir@duoc.cl", Rol.DIRECTOR);

    private Usuario usuario(Long id, String email, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setNombre("N" + id);
        u.setRol(rol);
        return u;
    }

    private Curso cursoCon(Usuario profesor) {
        Curso c = new Curso("CRS001", "Python", new Categoria("Tec"), "40 h", 25, 100, "x", 1000, "");
        c.setProfesorAsignado(profesor);
        return c;
    }

    private Calificacion nota(Usuario est, Curso c, double n) {
        Calificacion k = new Calificacion();
        k.setEstudiante(est);
        k.setCurso(c);
        k.setNota(n);
        k.setEvaluacion("Prueba");
        k.setFecha(LocalDate.now());
        return k;
    }

    private Asistencia asist(Usuario est, Curso c, boolean presente) {
        Asistencia a = new Asistencia();
        a.setEstudiante(est);
        a.setCurso(c);
        a.setFecha(LocalDate.now());
        a.setPresente(presente);
        return a;
    }

    private void assertEstado(HttpStatus esperado, ResponseStatusException ex) {
        assertEquals(esperado.value(), ex.getStatusCode().value());
    }

    // ---------- asignación ----------

    @Test
    void asignarProfesor_ok_actualizaNombreVisible() {
        Usuario profe = usuario(5L, "profe@duoc.cl", Rol.PROFESOR);
        profe.setApellidos("López");
        Curso c = cursoCon(null);
        when(cursos.findById("CRS001")).thenReturn(Optional.of(c));
        when(usuarios.findById(5L)).thenReturn(Optional.of(profe));
        when(cursos.save(any(Curso.class))).thenAnswer(i -> i.getArgument(0));

        Curso r = service.asignarProfesor("CRS001", 5L);

        assertEquals(5L, r.getProfesorId());
        assertEquals("N5 López", r.getProfesor());
    }

    @Test
    void asignarProfesor_usuarioSinRolProfesor_lanza400() {
        when(cursos.findById("CRS001")).thenReturn(Optional.of(cursoCon(null)));
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario(7L, "e@gmail.com", Rol.ESTUDIANTE)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.asignarProfesor("CRS001", 7L));
        assertEstado(HttpStatus.BAD_REQUEST, ex);
    }

    // ---------- calificaciones ----------

    private CalificacionRequest req(double nota) {
        return new CalificacionRequest("CRS001", 10L, "Prueba 1", nota, null);
    }

    @Test
    void registrarCalificacion_profesorAsignadoYEstudianteMatriculado_ok() {
        Usuario profe = usuario(5L, "profe@duoc.cl", Rol.PROFESOR);
        when(cursos.findById("CRS001")).thenReturn(Optional.of(cursoCon(profe)));
        when(usuarios.findById(10L)).thenReturn(Optional.of(usuario(10L, "e@gmail.com", Rol.ESTUDIANTE)));
        when(detalles.estaMatriculado("CRS001", 10L, EstadoBoleta.PAGADA)).thenReturn(true);
        when(usuarios.findByEmail("profe@duoc.cl")).thenReturn(Optional.of(profe));
        when(calificaciones.save(any(Calificacion.class))).thenAnswer(i -> i.getArgument(0));

        CalificacionResponse r = service.registrarCalificacion(req(5.55), PROFE);

        assertEquals(5.6, r.nota());          // se redondea a un decimal
        assertEquals(LocalDate.now(), r.fecha());
    }

    @Test
    void registrarCalificacion_profesorNoAsignado_lanza403() {
        when(cursos.findById("CRS001")).thenReturn(Optional.of(cursoCon(usuario(5L, "profe@duoc.cl", Rol.PROFESOR))));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrarCalificacion(req(6.0), OTRO_PROFE));

        assertEstado(HttpStatus.FORBIDDEN, ex);
        verify(calificaciones, never()).save(any());
    }

    @Test
    void registrarCalificacion_directorSoloLectura_lanza403() {
        when(cursos.findById("CRS001")).thenReturn(Optional.of(cursoCon(null)));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrarCalificacion(req(6.0), DIRECTOR));

        assertEstado(HttpStatus.FORBIDDEN, ex);
    }

    @Test
    void registrarCalificacion_estudianteNoMatriculado_lanza400() {
        Usuario profe = usuario(5L, "profe@duoc.cl", Rol.PROFESOR);
        when(cursos.findById("CRS001")).thenReturn(Optional.of(cursoCon(profe)));
        when(usuarios.findById(10L)).thenReturn(Optional.of(usuario(10L, "e@gmail.com", Rol.ESTUDIANTE)));
        when(detalles.estaMatriculado("CRS001", 10L, EstadoBoleta.PAGADA)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrarCalificacion(req(6.0), PROFE));

        assertEstado(HttpStatus.BAD_REQUEST, ex);
        verify(calificaciones, never()).save(any());
    }

    // ---------- asistencia ----------

    @Test
    void registrarAsistencia_actualizaElRegistroExistenteDelDia() {
        Usuario profe = usuario(5L, "profe@duoc.cl", Rol.PROFESOR);
        Curso c = cursoCon(profe);
        Usuario est = usuario(10L, "e@gmail.com", Rol.ESTUDIANTE);
        Asistencia existente = asist(est, c, false);
        LocalDate hoy = LocalDate.now();
        when(cursos.findById("CRS001")).thenReturn(Optional.of(c));
        when(usuarios.findByEmail("profe@duoc.cl")).thenReturn(Optional.of(profe));
        when(usuarios.findById(10L)).thenReturn(Optional.of(est));
        when(detalles.estaMatriculado("CRS001", 10L, EstadoBoleta.PAGADA)).thenReturn(true);
        when(asistencias.findByEstudianteIdAndCursoCodigoAndFecha(10L, "CRS001", hoy))
                .thenReturn(Optional.of(existente));
        when(asistencias.save(any(Asistencia.class))).thenAnswer(i -> i.getArgument(0));

        List<AsistenciaResponse> r = service.registrarAsistencia(new AsistenciaRequest("CRS001", hoy,
                List.of(new AsistenciaRequest.Registro(10L, true))), PROFE);

        assertTrue(r.get(0).presente());
        assertTrue(existente.isPresente());   // se actualizó el mismo registro, no se duplicó
    }

    // ---------- lectura y cálculos ----------

    @Test
    void estudiantesDelCurso_otroProfesor_lanza403() {
        when(cursos.findById("CRS001")).thenReturn(Optional.of(cursoCon(usuario(5L, "profe@duoc.cl", Rol.PROFESOR))));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.estudiantesDelCurso("CRS001", OTRO_PROFE));
        assertEstado(HttpStatus.FORBIDDEN, ex);
    }

    @Test
    void misCursos_calculaPromedioAprobacionYAsistencia() {
        Usuario est = usuario(10L, "e@gmail.com", Rol.ESTUDIANTE);
        Curso c = cursoCon(null);
        when(detalles.cursosDelEstudiante("e@gmail.com", EstadoBoleta.PAGADA)).thenReturn(List.of(c));
        when(calificaciones.findByEstudianteEmailAndCursoCodigo("e@gmail.com", "CRS001"))
                .thenReturn(List.of(nota(est, c, 3.0), nota(est, c, 5.0), nota(est, c, 4.5)));
        when(asistencias.findByEstudianteEmailAndCursoCodigo("e@gmail.com", "CRS001"))
                .thenReturn(List.of(asist(est, c, true), asist(est, c, true), asist(est, c, false), asist(est, c, true)));

        ResumenCursoEstudianteResponse r = service.misCursos("e@gmail.com").get(0);

        assertEquals(4.2, r.promedio());
        assertTrue(r.aprobado());
        assertEquals(75.0, r.porcentajeAsistencia());
        assertEquals(3, r.calificaciones());
    }

    @Test
    void misCursos_sinNotas_promedioYAprobadoNulos() {
        when(detalles.cursosDelEstudiante("e@gmail.com", EstadoBoleta.PAGADA)).thenReturn(List.of(cursoCon(null)));

        ResumenCursoEstudianteResponse r = service.misCursos("e@gmail.com").get(0);

        assertNull(r.promedio());
        assertNull(r.aprobado());
        assertNull(r.porcentajeAsistencia());
    }

    @Test
    void reporteGeneral_consolidaPorCurso() {
        Curso c = cursoCon(null);
        Usuario a = usuario(1L, "a@gmail.com", Rol.ESTUDIANTE);
        Usuario b = usuario(2L, "b@gmail.com", Rol.ESTUDIANTE);
        when(cursos.findAllByOrderByCodigoAsc()).thenReturn(List.of(c));
        when(detalles.estudiantesDelCurso("CRS001", EstadoBoleta.PAGADA)).thenReturn(List.of(a, b));
        when(calificaciones.findByCursoCodigoOrderByFechaAscIdAsc("CRS001"))
                .thenReturn(List.of(nota(a, c, 6.0), nota(b, c, 3.0)));
        when(asistencias.findByCursoCodigoOrderByFechaAsc("CRS001"))
                .thenReturn(List.of(asist(a, c, true), asist(b, c, false)));

        ReporteGeneralResponse r = service.reporteGeneral();

        assertEquals(1, r.totalCursos());
        assertEquals(1, r.cursosSinProfesor());
        assertEquals(2, r.totalMatriculas());
        assertEquals(4.5, r.promedioGeneral());
        assertEquals(50.0, r.porcentajeAprobacion());
        assertEquals(50.0, r.porcentajeAsistencia());
        assertEquals(2, r.cursos().get(0).inscritos());
    }
}

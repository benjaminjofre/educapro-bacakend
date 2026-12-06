package com.example.academico.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.academico.cliente.ServiciosCliente;
import com.example.academico.dto.*;
import com.example.academico.model.Asistencia;
import com.example.academico.model.Calificacion;
import com.example.academico.repository.AsistenciaRepository;
import com.example.academico.repository.CalificacionRepository;
import com.example.academico.security.UsuarioActual;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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
    @Mock CalificacionRepository calificaciones;
    @Mock AsistenciaRepository asistencias;
    @Mock ServiciosCliente servicios;
    @InjectMocks AcademicoService service;

    private final UsuarioActual profesor = new UsuarioActual(4L, "profe@duoc.cl", "PROFESOR", "Juan López");
    private final UsuarioActual otroProfesor = new UsuarioActual(8L, "otro@duoc.cl", "PROFESOR", "Otro");
    private final UsuarioActual director = new UsuarioActual(6L, "dir@duoc.cl", "DIRECTOR", "Dirección");
    private final UsuarioActual alumno = new UsuarioActual(3L, "ana@duoc.cl", "ESTUDIANTE", "Ana Pérez");

    private final Remotos.Curso crs001 = new Remotos.Curso("CRS001", "Programación", "Tecnología", "Juan López",
            4L, "profe@duoc.cl");
    private final Remotos.Usuario ana = new Remotos.Usuario(3L, "20000003K", "ana@duoc.cl", "ESTUDIANTE", "Ana Pérez");

    private static Calificacion nota(Long estudiante, String curso, double valor) {
        Calificacion c = new Calificacion();
        c.setEstudianteId(estudiante);
        c.setCursoCodigo(curso);
        c.setEvaluacion("Prueba");
        c.setNota(valor);
        c.setFecha(LocalDate.now());
        return c;
    }

    private static Asistencia asistencia(Long estudiante, String curso, boolean presente) {
        Asistencia a = new Asistencia();
        a.setEstudianteId(estudiante);
        a.setCursoCodigo(curso);
        a.setFecha(LocalDate.now());
        a.setPresente(presente);
        return a;
    }

    private static void assertEstado(HttpStatus esperado, ResponseStatusException ex) {
        assertEquals(esperado.value(), ex.getStatusCode().value());
    }

    @Test
    void esProfesorDe_usaElIdYSiNoHayIdElCorreo() {
        assertTrue(AcademicoService.esProfesorDe(crs001, profesor));
        assertFalse(AcademicoService.esProfesorDe(crs001, otroProfesor));
        Remotos.Curso sinId = new Remotos.Curso("CRS002", "Diseño", "Diseño", "Juan", null, "PROFE@duoc.cl");
        assertTrue(AcademicoService.esProfesorDe(sinId, profesor));
    }

    @Test
    void registrarCalificacion_profesorAsignadoYAlumnoMatriculado_guardaConQuienRegistro() {
        when(servicios.curso("CRS001")).thenReturn(crs001);
        when(servicios.usuario(3L)).thenReturn(ana);
        when(servicios.estaMatriculado("CRS001", 3L)).thenReturn(true);
        when(calificaciones.save(any(Calificacion.class))).thenAnswer(i -> i.getArgument(0));

        CalificacionResponse r = service.registrarCalificacion(
                new CalificacionRequest("CRS001", 3L, " Prueba 1 ", 5.55, null), profesor);

        assertEquals(5.6, r.nota());
        assertEquals("Prueba 1", r.evaluacion());
        assertEquals("Ana Pérez", r.estudianteNombre());
        assertEquals("Programación", r.cursoNombre());
        assertEquals("Juan López", r.registradaPor());
    }

    @Test
    void registrarCalificacion_profesorNoAsignado_lanza403() {
        when(servicios.curso("CRS001")).thenReturn(crs001);

        assertEstado(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.registrarCalificacion(new CalificacionRequest("CRS001", 3L, "P1", 5.0, null),
                        otroProfesor)));
        verify(calificaciones, never()).save(any());
    }

    @Test
    void registrarCalificacion_alumnoNoMatriculado_lanza400() {
        when(servicios.curso("CRS001")).thenReturn(crs001);
        when(servicios.usuario(3L)).thenReturn(ana);
        when(servicios.estaMatriculado("CRS001", 3L)).thenReturn(false);

        assertEstado(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.registrarCalificacion(new CalificacionRequest("CRS001", 3L, "P1", 5.0, null),
                        profesor)));
    }

    @Test
    void actualizarCalificacion_noPermiteCambiarDeEstudiante() {
        Calificacion c = nota(3L, "CRS001", 4.0);
        when(calificaciones.findById(1L)).thenReturn(Optional.of(c));
        when(servicios.curso("CRS001")).thenReturn(crs001);

        assertEstado(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.actualizarCalificacion(1L, new CalificacionRequest("CRS001", 99L, "P1", 6.0, null),
                        profesor)));
    }

    @Test
    void registrarAsistencia_actualizaElRegistroDelDiaSiYaExiste() {
        Asistencia existente = asistencia(3L, "CRS001", false);
        LocalDate hoy = LocalDate.now();
        when(servicios.curso("CRS001")).thenReturn(crs001);
        when(servicios.estudiantesDelCurso("CRS001")).thenReturn(List.of(3L));
        when(servicios.usuarios(List.of(3L))).thenReturn(Map.of(3L, ana));
        when(asistencias.findByEstudianteIdAndCursoCodigoAndFecha(3L, "CRS001", hoy))
                .thenReturn(Optional.of(existente));
        when(asistencias.save(any(Asistencia.class))).thenAnswer(i -> i.getArgument(0));

        List<AsistenciaResponse> r = service.registrarAsistencia(
                new AsistenciaRequest("CRS001", hoy, List.of(new AsistenciaRequest.Registro(3L, true))), profesor);

        assertEquals(1, r.size());
        assertTrue(r.get(0).presente());
        assertSame(existente, captura());
    }

    private Asistencia captura() {
        var captor = org.mockito.ArgumentCaptor.forClass(Asistencia.class);
        verify(asistencias).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void registrarAsistencia_alumnoNoMatriculado_lanza400SinGuardar() {
        when(servicios.curso("CRS001")).thenReturn(crs001);
        when(servicios.estudiantesDelCurso("CRS001")).thenReturn(List.of(5L));

        assertEstado(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException.class,
                () -> service.registrarAsistencia(new AsistenciaRequest("CRS001", LocalDate.now(),
                        List.of(new AsistenciaRequest.Registro(3L, true))), profesor)));
        verify(asistencias, never()).save(any());
    }

    @Test
    void estudiantesDelCurso_directorPuedeVer_yAlumnoNo() {
        when(servicios.curso("CRS001")).thenReturn(crs001);
        when(calificaciones.findByCursoCodigoOrderByFechaAscIdAsc("CRS001"))
                .thenReturn(List.of(nota(3L, "CRS001", 6.0), nota(3L, "CRS001", 4.0)));
        when(asistencias.findByCursoCodigoOrderByFechaAsc("CRS001"))
                .thenReturn(List.of(asistencia(3L, "CRS001", true), asistencia(3L, "CRS001", false)));
        when(servicios.estudiantesDelCurso("CRS001")).thenReturn(List.of(3L));
        when(servicios.usuarios(List.of(3L))).thenReturn(Map.of(3L, ana));

        List<EstudianteCursoResponse> r = service.estudiantesDelCurso("CRS001", director);

        assertEquals(1, r.size());
        assertEquals(5.0, r.get(0).promedio());
        assertEquals(50.0, r.get(0).porcentajeAsistencia());
        assertEquals("20000003K", r.get(0).run());

        assertEstado(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> service.estudiantesDelCurso("CRS001", alumno)));
    }

    @Test
    void misCursos_calculaPromedioAprobacionYAsistencia() {
        when(servicios.cursosDelEstudiante(3L)).thenReturn(List.of("CRS001"));
        when(servicios.cursos()).thenReturn(List.of(crs001));
        when(calificaciones.findByEstudianteIdAndCursoCodigo(3L, "CRS001"))
                .thenReturn(List.of(nota(3L, "CRS001", 3.0), nota(3L, "CRS001", 4.0)));
        when(asistencias.findByEstudianteIdAndCursoCodigo(3L, "CRS001"))
                .thenReturn(List.of(asistencia(3L, "CRS001", true)));

        ResumenCursoEstudianteResponse r = service.misCursos(alumno).get(0);

        assertEquals(3.5, r.promedio());
        assertFalse(r.aprobado());
        assertEquals(100.0, r.porcentajeAsistencia());
        assertEquals("Juan López", r.profesor());
    }

    @Test
    void reporteGeneral_consolidaPorCurso() {
        Remotos.Curso sinProfe = new Remotos.Curso("CRS003", "Marketing", "Marketing", "Carlos", null, null);
        when(servicios.cursos()).thenReturn(List.of(crs001, sinProfe));
        when(servicios.matriculas()).thenReturn(Map.of("CRS001", List.of(3L, 7L)));
        when(calificaciones.findByCursoCodigoOrderByFechaAscIdAsc("CRS001"))
                .thenReturn(List.of(nota(3L, "CRS001", 6.0), nota(7L, "CRS001", 3.0)));
        when(calificaciones.findByCursoCodigoOrderByFechaAscIdAsc("CRS003")).thenReturn(List.of());
        when(asistencias.findByCursoCodigoOrderByFechaAsc(any())).thenReturn(List.of());

        ReporteGeneralResponse r = service.reporteGeneral();

        assertEquals(2, r.totalCursos());
        assertEquals(1, r.cursosSinProfesor());
        assertEquals(2, r.totalMatriculas());
        assertEquals(50.0, r.porcentajeAprobacion());
        assertEquals(4.5, r.cursos().get(0).promedio());
        assertNull(r.cursos().get(1).promedio());
    }

    @Test
    void tasaAprobacionGlobal_sinNotas_esNula() {
        when(calificaciones.findAll()).thenReturn(List.of());
        assertNull(service.tasaAprobacionGlobal());

        when(calificaciones.findAll()).thenReturn(List.of(nota(3L, "CRS001", 7.0), nota(7L, "CRS001", 2.0),
                nota(7L, "CRS002", 4.0)));
        assertEquals(66.7, service.tasaAprobacionGlobal());
    }
}

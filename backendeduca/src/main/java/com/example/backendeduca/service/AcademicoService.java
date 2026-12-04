package com.example.backendeduca.service;

import com.example.backendeduca.dto.*;
import com.example.backendeduca.model.*;
import com.example.backendeduca.repository.*;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Gestión académica: asignación de profesores, calificaciones, asistencia y reportes.
 *
 * Reglas de acceso (privacidad):
 * - PROFESOR: solo ve y registra datos de los cursos que tiene asignados.
 * - ESTUDIANTE: solo ve su propia información.
 * - COORDINADOR / DIRECTOR: consultan todos los cursos (solo lectura); el coordinador asigna profesores.
 * - ADMIN: acceso total.
 * Un estudiante está matriculado en un curso si tiene una boleta PAGADA que lo incluye.
 */
@Service
public class AcademicoService {
    public static final double NOTA_APROBACION = 4.0;

    private final CursoRepository cursos;
    private final UsuarioRepository usuarios;
    private final DetalleBoletaRepository detalles;
    private final CalificacionRepository calificaciones;
    private final AsistenciaRepository asistencias;

    public AcademicoService(CursoRepository cursos, UsuarioRepository usuarios, DetalleBoletaRepository detalles,
                            CalificacionRepository calificaciones, AsistenciaRepository asistencias) {
        this.cursos = cursos;
        this.usuarios = usuarios;
        this.detalles = detalles;
        this.calificaciones = calificaciones;
        this.asistencias = asistencias;
    }

    /** Quién hace la petición: su correo y su rol. */
    public record Actor(String email, Rol rol) {
        boolean es(Rol... roles) { return Arrays.asList(roles).contains(rol); }
    }

    // ===================== Coordinador: profesores y asignación =====================

    @Transactional(readOnly = true)
    public List<UsuarioResponse> profesores() {
        return usuarios.findByRolOrderByNombreAsc(Rol.PROFESOR).stream().map(UsuarioResponse::de).toList();
    }

    @Transactional
    public Curso asignarProfesor(String codigo, Long profesorId) {
        Curso curso = curso(codigo);
        Usuario profesor = usuarios.findById(profesorId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado: " + profesorId));
        if (profesor.getRol() != Rol.PROFESOR) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El usuario no tiene rol PROFESOR");
        }
        curso.setProfesorAsignado(profesor);
        curso.setProfesor(nombre(profesor));
        return cursos.save(curso);
    }

    // ===================== Profesor =====================

    @Transactional(readOnly = true)
    public List<Curso> cursosDelProfesor(String email) {
        return cursos.findByProfesorAsignadoEmailOrderByCodigoAsc(email);
    }

    @Transactional(readOnly = true)
    public List<EstudianteCursoResponse> estudiantesDelCurso(String codigo, Actor actor) {
        Curso curso = cursoLegible(codigo, actor);
        Map<Long, List<Calificacion>> notas = calificaciones.findByCursoCodigoOrderByFechaAscIdAsc(codigo).stream()
                .collect(Collectors.groupingBy(c -> c.getEstudiante().getId()));
        Map<Long, List<Asistencia>> asist = asistencias.findByCursoCodigoOrderByFechaAsc(codigo).stream()
                .collect(Collectors.groupingBy(a -> a.getEstudiante().getId()));
        return detalles.estudiantesDelCurso(curso.getCodigo(), EstadoBoleta.PAGADA).stream()
                .map(u -> new EstudianteCursoResponse(u.getId(), u.getRun(), nombre(u), u.getEmail(),
                        promedio(notas.getOrDefault(u.getId(), List.of())),
                        porcentajeAsistencia(asist.getOrDefault(u.getId(), List.of()))))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CalificacionResponse> calificacionesDelCurso(String codigo, Actor actor) {
        cursoLegible(codigo, actor);
        return calificaciones.findByCursoCodigoOrderByFechaAscIdAsc(codigo).stream()
                .map(CalificacionResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<AsistenciaResponse> asistenciasDelCurso(String codigo, Actor actor) {
        cursoLegible(codigo, actor);
        return asistencias.findByCursoCodigoOrderByFechaAsc(codigo).stream().map(AsistenciaResponse::de).toList();
    }

    @Transactional
    public CalificacionResponse registrarCalificacion(CalificacionRequest r, Actor actor) {
        Curso curso = cursoEditable(r.cursoCodigo(), actor);
        Usuario estudiante = estudianteMatriculado(curso, r.estudianteId());
        Calificacion c = new Calificacion();
        c.setCurso(curso);
        c.setEstudiante(estudiante);
        aplicar(c, r, actor);
        return CalificacionResponse.de(calificaciones.save(c));
    }

    @Transactional
    public CalificacionResponse actualizarCalificacion(Long id, CalificacionRequest r, Actor actor) {
        Calificacion c = calificacion(id);
        cursoEditable(c.getCurso().getCodigo(), actor);
        if (!c.getCurso().getCodigo().equals(r.cursoCodigo()) || !c.getEstudiante().getId().equals(r.estudianteId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se puede cambiar el curso ni el estudiante de una calificación");
        }
        aplicar(c, r, actor);
        return CalificacionResponse.de(calificaciones.save(c));
    }

    @Transactional
    public void eliminarCalificacion(Long id, Actor actor) {
        Calificacion c = calificacion(id);
        cursoEditable(c.getCurso().getCodigo(), actor);
        calificaciones.delete(c);
    }

    /** Pasa lista: crea o actualiza la asistencia de cada estudiante para esa fecha. */
    @Transactional
    public List<AsistenciaResponse> registrarAsistencia(AsistenciaRequest r, Actor actor) {
        Curso curso = cursoEditable(r.cursoCodigo(), actor);
        Usuario registrador = usuarios.findByEmail(actor.email()).orElse(null);
        List<AsistenciaResponse> resultado = new ArrayList<>();
        for (AsistenciaRequest.Registro reg : r.registros()) {
            Usuario estudiante = estudianteMatriculado(curso, reg.estudianteId());
            Asistencia a = asistencias
                    .findByEstudianteIdAndCursoCodigoAndFecha(estudiante.getId(), curso.getCodigo(), r.fecha())
                    .orElseGet(Asistencia::new);
            a.setEstudiante(estudiante);
            a.setCurso(curso);
            a.setFecha(r.fecha());
            a.setPresente(reg.presente());
            a.setRegistradaPor(registrador);
            resultado.add(AsistenciaResponse.de(asistencias.save(a)));
        }
        return resultado;
    }

    // ===================== Estudiante (solo su información) =====================

    @Transactional(readOnly = true)
    public List<ResumenCursoEstudianteResponse> misCursos(String email) {
        return detalles.cursosDelEstudiante(email, EstadoBoleta.PAGADA).stream().map(curso -> {
            List<Calificacion> notas = calificaciones.findByEstudianteEmailAndCursoCodigo(email, curso.getCodigo());
            List<Asistencia> asist = asistencias.findByEstudianteEmailAndCursoCodigo(email, curso.getCodigo());
            Double prom = promedio(notas);
            return new ResumenCursoEstudianteResponse(curso.getCodigo(), curso.getNombre(), curso.getProfesor(),
                    notas.size(), prom, prom == null ? null : prom >= NOTA_APROBACION,
                    asist.size(), porcentajeAsistencia(asist));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<CalificacionResponse> misCalificaciones(String email) {
        return calificaciones.findByEstudianteEmailOrderByFechaDescIdDesc(email).stream()
                .map(CalificacionResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<AsistenciaResponse> misAsistencias(String email) {
        return asistencias.findByEstudianteEmailOrderByFechaDesc(email).stream().map(AsistenciaResponse::de).toList();
    }

    // ===================== Reportes (director, coordinador, admin) =====================

    @Transactional(readOnly = true)
    public ReporteGeneralResponse reporteGeneral() {
        List<Curso> todos = cursos.findAllByOrderByCodigoAsc();
        List<ReporteCursoResponse> porCurso = new ArrayList<>();
        List<Double> promediosAlumno = new ArrayList<>();
        List<Asistencia> todasAsistencias = new ArrayList<>();
        int matriculas = 0;

        for (Curso curso : todos) {
            List<Usuario> inscritos = detalles.estudiantesDelCurso(curso.getCodigo(), EstadoBoleta.PAGADA);
            List<Double> promedios = promediosPorEstudiante(
                    calificaciones.findByCursoCodigoOrderByFechaAscIdAsc(curso.getCodigo()));
            List<Asistencia> asist = asistencias.findByCursoCodigoOrderByFechaAsc(curso.getCodigo());

            matriculas += inscritos.size();
            promediosAlumno.addAll(promedios);
            todasAsistencias.addAll(asist);
            porCurso.add(new ReporteCursoResponse(curso.getCodigo(), curso.getNombre(), curso.getArea(),
                    curso.getProfesor(), curso.getProfesorId(), inscritos.size(),
                    redondear(promedioSimple(promedios)), porcentajeAprobacion(promedios),
                    porcentajeAsistencia(asist)));
        }
        int sinProfesor = (int) todos.stream().filter(c -> c.getProfesorAsignado() == null).count();
        return new ReporteGeneralResponse(todos.size(), sinProfesor, matriculas,
                redondear(promedioSimple(promediosAlumno)), porcentajeAprobacion(promediosAlumno),
                porcentajeAsistencia(todasAsistencias), porCurso);
    }

    /** % de estudiantes (con notas) cuyo promedio es >= 4.0, sobre todos los cursos. null si no hay notas. */
    @Transactional(readOnly = true)
    public Double tasaAprobacionGlobal() {
        List<Double> promedios = new ArrayList<>();
        for (Curso c : cursos.findAll()) {
            promedios.addAll(promediosPorEstudiante(calificaciones.findByCursoCodigoOrderByFechaAscIdAsc(c.getCodigo())));
        }
        return porcentajeAprobacion(promedios);
    }

    // ===================== Reglas de acceso =====================

    /** Lectura: ADMIN, COORDINADOR, DIRECTOR ven todo; PROFESOR solo sus cursos asignados. */
    private Curso cursoLegible(String codigo, Actor actor) {
        Curso curso = curso(codigo);
        if (actor.es(Rol.ADMIN, Rol.COORDINADOR, Rol.DIRECTOR)) return curso;
        if (actor.es(Rol.PROFESOR) && esProfesorDe(curso, actor)) return curso;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a este curso");
    }

    /** Escritura (notas y asistencia): ADMIN o el PROFESOR asignado al curso. */
    private Curso cursoEditable(String codigo, Actor actor) {
        Curso curso = curso(codigo);
        if (actor.es(Rol.ADMIN)) return curso;
        if (actor.es(Rol.PROFESOR) && esProfesorDe(curso, actor)) return curso;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Solo el profesor asignado puede registrar notas o asistencia en este curso");
    }

    private static boolean esProfesorDe(Curso curso, Actor actor) {
        return curso.getProfesorAsignado() != null
                && curso.getProfesorAsignado().getEmail().equalsIgnoreCase(actor.email());
    }

    private Usuario estudianteMatriculado(Curso curso, Long estudianteId) {
        Usuario u = usuarios.findById(estudianteId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudiante no encontrado: " + estudianteId));
        if (!detalles.estaMatriculado(curso.getCodigo(), u.getId(), EstadoBoleta.PAGADA)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estudiante " + estudianteId + " no está matriculado en " + curso.getCodigo());
        }
        return u;
    }

    private void aplicar(Calificacion c, CalificacionRequest r, Actor actor) {
        c.setEvaluacion(r.evaluacion().trim());
        c.setNota(Math.round(r.nota() * 10) / 10.0);
        c.setFecha(r.fecha() != null ? r.fecha() : LocalDate.now());
        c.setRegistradaPor(usuarios.findByEmail(actor.email()).orElse(null));
    }

    private Curso curso(String codigo) {
        return cursos.findById(codigo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + codigo));
    }

    private Calificacion calificacion(Long id) {
        return calificaciones.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Calificación no encontrada: " + id));
    }

    // ===================== Cálculos =====================

    static String nombre(Usuario u) {
        String n = u.getNombre() == null ? "" : u.getNombre();
        return u.getApellidos() == null ? n : (n + " " + u.getApellidos()).trim();
    }

    static Double promedio(List<Calificacion> notas) {
        return redondear(promedioSimple(notas.stream().map(Calificacion::getNota).toList()));
    }

    private static List<Double> promediosPorEstudiante(List<Calificacion> notas) {
        return notas.stream()
                .collect(Collectors.groupingBy(c -> c.getEstudiante().getId(), LinkedHashMap::new,
                        Collectors.averagingDouble(Calificacion::getNota)))
                .values().stream().map(Function.identity()).toList();
    }

    private static Double promedioSimple(List<Double> valores) {
        return valores.isEmpty() ? null : valores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    static Double porcentajeAprobacion(List<Double> promedios) {
        if (promedios.isEmpty()) return null;
        long aprobados = promedios.stream().filter(p -> redondear(p) >= NOTA_APROBACION).count();
        return redondear(aprobados * 100.0 / promedios.size());
    }

    static Double porcentajeAsistencia(List<Asistencia> registros) {
        if (registros.isEmpty()) return null;
        long presentes = registros.stream().filter(Asistencia::isPresente).count();
        return redondear(presentes * 100.0 / registros.size());
    }

    private static Double redondear(Double v) {
        return v == null ? null : Math.round(v * 10) / 10.0;
    }
}

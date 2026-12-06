package com.example.academico.service;

import com.example.academico.cliente.ServiciosCliente;
import com.example.academico.dto.*;
import com.example.academico.model.Asistencia;
import com.example.academico.model.Calificacion;
import com.example.academico.repository.AsistenciaRepository;
import com.example.academico.repository.CalificacionRepository;
import com.example.academico.security.UsuarioActual;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AcademicoService {
    public static final double NOTA_APROBACION = 4.0;

    private final CalificacionRepository calificaciones;
    private final AsistenciaRepository asistencias;
    private final ServiciosCliente servicios;

    public AcademicoService(CalificacionRepository calificaciones, AsistenciaRepository asistencias,
                            ServiciosCliente servicios) {
        this.calificaciones = calificaciones;
        this.asistencias = asistencias;
        this.servicios = servicios;
    }

    @Transactional(readOnly = true)
    public List<EstudianteCursoResponse> estudiantesDelCurso(String codigo, UsuarioActual actor) {
        cursoLegible(codigo, actor);
        Map<Long, List<Calificacion>> notas = calificaciones.findByCursoCodigoOrderByFechaAscIdAsc(codigo).stream()
                .collect(Collectors.groupingBy(Calificacion::getEstudianteId));
        Map<Long, List<Asistencia>> asist = asistencias.findByCursoCodigoOrderByFechaAsc(codigo).stream()
                .collect(Collectors.groupingBy(Asistencia::getEstudianteId));
        List<Long> ids = servicios.estudiantesDelCurso(codigo);
        Map<Long, Remotos.Usuario> usuarios = servicios.usuarios(ids);
        return ids.stream().map(id -> {
            Remotos.Usuario u = usuarios.get(id);
            return new EstudianteCursoResponse(id, u != null ? u.run() : null, nombre(usuarios, id),
                    u != null ? u.email() : null,
                    promedio(notas.getOrDefault(id, List.of())),
                    porcentajeAsistencia(asist.getOrDefault(id, List.of())));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<CalificacionResponse> calificacionesDelCurso(String codigo, UsuarioActual actor) {
        Remotos.Curso curso = cursoLegible(codigo, actor);
        List<Calificacion> lista = calificaciones.findByCursoCodigoOrderByFechaAscIdAsc(codigo);
        Map<Long, Remotos.Usuario> usuarios = servicios.usuarios(
                lista.stream().map(Calificacion::getEstudianteId).toList());
        return lista.stream()
                .map(c -> CalificacionResponse.de(c, curso.nombre(), nombre(usuarios, c.getEstudianteId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AsistenciaResponse> asistenciasDelCurso(String codigo, UsuarioActual actor) {
        Remotos.Curso curso = cursoLegible(codigo, actor);
        List<Asistencia> lista = asistencias.findByCursoCodigoOrderByFechaAsc(codigo);
        Map<Long, Remotos.Usuario> usuarios = servicios.usuarios(
                lista.stream().map(Asistencia::getEstudianteId).toList());
        return lista.stream()
                .map(a -> AsistenciaResponse.de(a, curso.nombre(), nombre(usuarios, a.getEstudianteId())))
                .toList();
    }

    @Transactional
    public CalificacionResponse registrarCalificacion(CalificacionRequest r, UsuarioActual actor) {
        Remotos.Curso curso = cursoEditable(r.cursoCodigo(), actor);
        Remotos.Usuario estudiante = estudianteMatriculado(curso, r.estudianteId());
        Calificacion c = new Calificacion();
        c.setCursoCodigo(curso.codigo());
        c.setEstudianteId(estudiante.id());
        aplicar(c, r, actor);
        return CalificacionResponse.de(calificaciones.save(c), curso.nombre(), estudiante.nombreCompleto());
    }

    @Transactional
    public CalificacionResponse actualizarCalificacion(Long id, CalificacionRequest r, UsuarioActual actor) {
        Calificacion c = calificacion(id);
        Remotos.Curso curso = cursoEditable(c.getCursoCodigo(), actor);
        if (!c.getCursoCodigo().equals(r.cursoCodigo()) || !c.getEstudianteId().equals(r.estudianteId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se puede cambiar el curso ni el estudiante de una calificación");
        }
        aplicar(c, r, actor);
        Map<Long, Remotos.Usuario> usuarios = servicios.usuarios(List.of(c.getEstudianteId()));
        return CalificacionResponse.de(calificaciones.save(c), curso.nombre(), nombre(usuarios, c.getEstudianteId()));
    }

    @Transactional
    public void eliminarCalificacion(Long id, UsuarioActual actor) {
        Calificacion c = calificacion(id);
        cursoEditable(c.getCursoCodigo(), actor);
        calificaciones.delete(c);
    }

    @Transactional
    public List<AsistenciaResponse> registrarAsistencia(AsistenciaRequest r, UsuarioActual actor) {
        Remotos.Curso curso = cursoEditable(r.cursoCodigo(), actor);
        Set<Long> matriculados = new HashSet<>(servicios.estudiantesDelCurso(curso.codigo()));
        for (AsistenciaRequest.Registro reg : r.registros()) {
            if (!matriculados.contains(reg.estudianteId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El estudiante " + reg.estudianteId() + " no está matriculado en " + curso.codigo());
            }
        }
        Map<Long, Remotos.Usuario> usuarios = servicios.usuarios(
                r.registros().stream().map(AsistenciaRequest.Registro::estudianteId).toList());
        List<AsistenciaResponse> resultado = new ArrayList<>();
        for (AsistenciaRequest.Registro reg : r.registros()) {
            Asistencia a = asistencias
                    .findByEstudianteIdAndCursoCodigoAndFecha(reg.estudianteId(), curso.codigo(), r.fecha())
                    .orElseGet(Asistencia::new);
            a.setEstudianteId(reg.estudianteId());
            a.setCursoCodigo(curso.codigo());
            a.setFecha(r.fecha());
            a.setPresente(reg.presente());
            a.setRegistradaPorId(actor.id());
            resultado.add(AsistenciaResponse.de(asistencias.save(a), curso.nombre(),
                    nombre(usuarios, reg.estudianteId())));
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<ResumenCursoEstudianteResponse> misCursos(UsuarioActual yo) {
        List<String> codigos = servicios.cursosDelEstudiante(yo.id());
        if (codigos.isEmpty()) return List.of();
        Map<String, Remotos.Curso> cursos = cursosPorCodigo();
        return codigos.stream().map(codigo -> {
            Remotos.Curso curso = cursos.get(codigo);
            List<Calificacion> notas = calificaciones.findByEstudianteIdAndCursoCodigo(yo.id(), codigo);
            List<Asistencia> asist = asistencias.findByEstudianteIdAndCursoCodigo(yo.id(), codigo);
            Double prom = promedio(notas);
            return new ResumenCursoEstudianteResponse(codigo, curso != null ? curso.nombre() : codigo,
                    curso != null ? curso.profesor() : null, notas.size(), prom,
                    prom == null ? null : prom >= NOTA_APROBACION, asist.size(), porcentajeAsistencia(asist));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<CalificacionResponse> misCalificaciones(UsuarioActual yo) {
        List<Calificacion> lista = calificaciones.findByEstudianteIdOrderByFechaDescIdDesc(yo.id());
        if (lista.isEmpty()) return List.of();
        Map<String, Remotos.Curso> cursos = cursosPorCodigo();
        return lista.stream()
                .map(c -> CalificacionResponse.de(c, nombreCurso(cursos, c.getCursoCodigo()), yo.nombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AsistenciaResponse> misAsistencias(UsuarioActual yo) {
        List<Asistencia> lista = asistencias.findByEstudianteIdOrderByFechaDesc(yo.id());
        if (lista.isEmpty()) return List.of();
        Map<String, Remotos.Curso> cursos = cursosPorCodigo();
        return lista.stream()
                .map(a -> AsistenciaResponse.de(a, nombreCurso(cursos, a.getCursoCodigo()), yo.nombre()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ReporteGeneralResponse reporteGeneral() {
        List<Remotos.Curso> todos = servicios.cursos();
        Map<String, List<Long>> matriculas = servicios.matriculas();
        List<ReporteCursoResponse> porCurso = new ArrayList<>();
        List<Double> promediosAlumno = new ArrayList<>();
        List<Asistencia> todasAsistencias = new ArrayList<>();
        int totalMatriculas = 0;

        for (Remotos.Curso curso : todos) {
            int inscritos = matriculas.getOrDefault(curso.codigo(), List.of()).size();
            List<Double> promedios = promediosPorEstudiante(
                    calificaciones.findByCursoCodigoOrderByFechaAscIdAsc(curso.codigo()));
            List<Asistencia> asist = asistencias.findByCursoCodigoOrderByFechaAsc(curso.codigo());

            totalMatriculas += inscritos;
            promediosAlumno.addAll(promedios);
            todasAsistencias.addAll(asist);
            porCurso.add(new ReporteCursoResponse(curso.codigo(), curso.nombre(), curso.area(),
                    curso.profesor(), curso.profesorId(), inscritos,
                    redondear(promedioSimple(promedios)), porcentajeAprobacion(promedios),
                    porcentajeAsistencia(asist)));
        }
        int sinProfesor = (int) todos.stream()
                .filter(c -> c.profesorId() == null && c.profesorEmail() == null).count();
        return new ReporteGeneralResponse(todos.size(), sinProfesor, totalMatriculas,
                redondear(promedioSimple(promediosAlumno)), porcentajeAprobacion(promediosAlumno),
                porcentajeAsistencia(todasAsistencias), porCurso);
    }

    @Transactional(readOnly = true)
    public Double tasaAprobacionGlobal() {
        List<Double> promedios = new ArrayList<>();
        calificaciones.findAll().stream()
                .collect(Collectors.groupingBy(Calificacion::getCursoCodigo))
                .values()
                .forEach(notas -> promedios.addAll(promediosPorEstudiante(notas)));
        return porcentajeAprobacion(promedios);
    }

    @Transactional(readOnly = true)
    public boolean tieneRegistros(Long usuarioId) {
        return calificaciones.existsByEstudianteIdOrRegistradaPorId(usuarioId, usuarioId)
                || asistencias.existsByEstudianteIdOrRegistradaPorId(usuarioId, usuarioId);
    }

    private Remotos.Curso cursoLegible(String codigo, UsuarioActual actor) {
        Remotos.Curso curso = servicios.curso(codigo);
        if (actor.es("ADMIN", "COORDINADOR", "DIRECTOR")) return curso;
        if (actor.es("PROFESOR") && esProfesorDe(curso, actor)) return curso;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a este curso");
    }

    private Remotos.Curso cursoEditable(String codigo, UsuarioActual actor) {
        Remotos.Curso curso = servicios.curso(codigo);
        if (actor.es("ADMIN")) return curso;
        if (actor.es("PROFESOR") && esProfesorDe(curso, actor)) return curso;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Solo el profesor asignado puede registrar notas o asistencia en este curso");
    }

    static boolean esProfesorDe(Remotos.Curso curso, UsuarioActual actor) {
        if (curso.profesorId() != null && actor.id() != null) {
            return curso.profesorId().equals(actor.id());
        }
        return curso.profesorEmail() != null && curso.profesorEmail().equalsIgnoreCase(actor.email());
    }

    private Remotos.Usuario estudianteMatriculado(Remotos.Curso curso, Long estudianteId) {
        Remotos.Usuario u = servicios.usuario(estudianteId);
        if (!servicios.estaMatriculado(curso.codigo(), estudianteId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El estudiante " + estudianteId + " no está matriculado en " + curso.codigo());
        }
        return u;
    }

    private static void aplicar(Calificacion c, CalificacionRequest r, UsuarioActual actor) {
        c.setEvaluacion(r.evaluacion().trim());
        c.setNota(Math.round(r.nota() * 10) / 10.0);
        c.setFecha(r.fecha() != null ? r.fecha() : LocalDate.now());
        c.setRegistradaPorId(actor.id());
        c.setRegistradaPorNombre(actor.nombre());
    }

    private Calificacion calificacion(Long id) {
        return calificaciones.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Calificación no encontrada: " + id));
    }

    private Map<String, Remotos.Curso> cursosPorCodigo() {
        return servicios.cursos().stream().collect(Collectors.toMap(Remotos.Curso::codigo, Function.identity()));
    }

    private static String nombreCurso(Map<String, Remotos.Curso> cursos, String codigo) {
        Remotos.Curso c = cursos.get(codigo);
        return c != null ? c.nombre() : codigo;
    }

    private static String nombre(Map<Long, Remotos.Usuario> usuarios, Long id) {
        Remotos.Usuario u = usuarios.get(id);
        return u != null ? u.nombreCompleto() : "Usuario " + id;
    }

    static Double promedio(List<Calificacion> notas) {
        return redondear(promedioSimple(notas.stream().map(Calificacion::getNota).toList()));
    }

    private static List<Double> promediosPorEstudiante(List<Calificacion> notas) {
        return new ArrayList<>(notas.stream()
                .collect(Collectors.groupingBy(Calificacion::getEstudianteId, LinkedHashMap::new,
                        Collectors.averagingDouble(Calificacion::getNota)))
                .values());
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

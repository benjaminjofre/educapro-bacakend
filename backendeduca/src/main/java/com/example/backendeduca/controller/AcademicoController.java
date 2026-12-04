package com.example.backendeduca.controller;

import com.example.backendeduca.dto.*;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.model.Rol;
import com.example.backendeduca.service.AcademicoService;
import com.example.backendeduca.service.AcademicoService.Actor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Gestión académica",
        description = "Asignación de profesores, calificaciones, asistencia, seguimiento del estudiante y reportes")
public class AcademicoController {
    private final AcademicoService service;

    public AcademicoController(AcademicoService service) {
        this.service = service;
    }

    static Actor actor(Authentication auth) {
        String rol = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        return new Actor(auth.getName(), Rol.valueOf(rol));
    }

    // ---------- Coordinador ----------

    @GetMapping("/profesores")
    @Operation(summary = "Listar profesores (COORDINADOR, ADMIN)")
    public List<UsuarioResponse> profesores() {
        return service.profesores();
    }

    @PutMapping("/cursos/{codigo}/profesor")
    @Operation(summary = "Asignar profesor a un curso (COORDINADOR, ADMIN)")
    public Curso asignarProfesor(@PathVariable String codigo, @Valid @RequestBody AsignarProfesorRequest req) {
        return service.asignarProfesor(codigo, req.profesorId());
    }

    // ---------- Profesor (y lectura para coordinador / director / admin) ----------

    @GetMapping("/profesor/cursos")
    @Operation(summary = "Cursos asignados al profesor autenticado (PROFESOR)")
    public List<Curso> misCursosComoProfesor(@Parameter(hidden = true) Authentication auth) {
        return service.cursosDelProfesor(auth.getName());
    }

    @GetMapping("/cursos/{codigo}/estudiantes")
    @Operation(summary = "Estudiantes matriculados con su promedio y asistencia")
    public List<EstudianteCursoResponse> estudiantes(@PathVariable String codigo,
                                                     @Parameter(hidden = true) Authentication auth) {
        return service.estudiantesDelCurso(codigo, actor(auth));
    }

    @GetMapping("/cursos/{codigo}/calificaciones")
    @Operation(summary = "Calificaciones de un curso")
    public List<CalificacionResponse> calificacionesCurso(@PathVariable String codigo,
                                                          @Parameter(hidden = true) Authentication auth) {
        return service.calificacionesDelCurso(codigo, actor(auth));
    }

    @GetMapping("/cursos/{codigo}/asistencias")
    @Operation(summary = "Asistencia de un curso")
    public List<AsistenciaResponse> asistenciasCurso(@PathVariable String codigo,
                                                     @Parameter(hidden = true) Authentication auth) {
        return service.asistenciasDelCurso(codigo, actor(auth));
    }

    @PostMapping("/calificaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una calificación (PROFESOR asignado, ADMIN)")
    public CalificacionResponse registrarCalificacion(@Valid @RequestBody CalificacionRequest req,
                                                      @Parameter(hidden = true) Authentication auth) {
        return service.registrarCalificacion(req, actor(auth));
    }

    @PutMapping("/calificaciones/{id}")
    @Operation(summary = "Corregir una calificación (PROFESOR asignado, ADMIN)")
    public CalificacionResponse actualizarCalificacion(@PathVariable Long id,
                                                       @Valid @RequestBody CalificacionRequest req,
                                                       @Parameter(hidden = true) Authentication auth) {
        return service.actualizarCalificacion(id, req, actor(auth));
    }

    @DeleteMapping("/calificaciones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una calificación (PROFESOR asignado, ADMIN)")
    public void eliminarCalificacion(@PathVariable Long id, @Parameter(hidden = true) Authentication auth) {
        service.eliminarCalificacion(id, actor(auth));
    }

    @PostMapping("/asistencias")
    @Operation(summary = "Pasar lista de una clase (PROFESOR asignado, ADMIN)")
    public List<AsistenciaResponse> registrarAsistencia(@Valid @RequestBody AsistenciaRequest req,
                                                        @Parameter(hidden = true) Authentication auth) {
        return service.registrarAsistencia(req, actor(auth));
    }

    // ---------- Estudiante: solo su propia información ----------

    @GetMapping("/estudiante/cursos")
    @Operation(summary = "Mis cursos con promedio, estado y % de asistencia (ESTUDIANTE)")
    public List<ResumenCursoEstudianteResponse> misCursos(@Parameter(hidden = true) Authentication auth) {
        return service.misCursos(auth.getName());
    }

    @GetMapping("/estudiante/calificaciones")
    @Operation(summary = "Mis calificaciones (ESTUDIANTE)")
    public List<CalificacionResponse> misCalificaciones(@Parameter(hidden = true) Authentication auth) {
        return service.misCalificaciones(auth.getName());
    }

    @GetMapping("/estudiante/asistencias")
    @Operation(summary = "Mi asistencia (ESTUDIANTE)")
    public List<AsistenciaResponse> misAsistencias(@Parameter(hidden = true) Authentication auth) {
        return service.misAsistencias(auth.getName());
    }

    // ---------- Reportes ----------

    @GetMapping("/reportes/academico")
    @Operation(summary = "Reporte académico consolidado por curso (DIRECTOR, COORDINADOR, ADMIN)")
    public ReporteGeneralResponse reporte() {
        return service.reporteGeneral();
    }
}

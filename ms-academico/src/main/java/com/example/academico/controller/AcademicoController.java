package com.example.academico.controller;

import com.example.academico.dto.*;
import com.example.academico.security.UsuarioActual;
import com.example.academico.service.AcademicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Gestión académica",
        description = "Calificaciones, asistencia, seguimiento del estudiante y reportes")
public class AcademicoController {
    private final AcademicoService service;

    public AcademicoController(AcademicoService service) {
        this.service = service;
    }

    @GetMapping("/cursos/{codigo}/estudiantes")
    @Operation(summary = "Estudiantes matriculados con su promedio y asistencia")
    public List<EstudianteCursoResponse> estudiantes(@PathVariable String codigo,
                                                     @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.estudiantesDelCurso(codigo, yo);
    }

    @GetMapping("/cursos/{codigo}/calificaciones")
    @Operation(summary = "Calificaciones de un curso")
    public List<CalificacionResponse> calificacionesCurso(@PathVariable String codigo,
                                                          @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.calificacionesDelCurso(codigo, yo);
    }

    @GetMapping("/cursos/{codigo}/asistencias")
    @Operation(summary = "Asistencia de un curso")
    public List<AsistenciaResponse> asistenciasCurso(@PathVariable String codigo,
                                                     @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.asistenciasDelCurso(codigo, yo);
    }

    @PostMapping("/calificaciones")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una calificación (PROFESOR asignado, ADMIN)")
    public CalificacionResponse registrarCalificacion(@Valid @RequestBody CalificacionRequest req,
                                                      @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.registrarCalificacion(req, yo);
    }

    @PutMapping("/calificaciones/{id}")
    @Operation(summary = "Corregir una calificación (PROFESOR asignado, ADMIN)")
    public CalificacionResponse actualizarCalificacion(@PathVariable Long id,
                                                       @Valid @RequestBody CalificacionRequest req,
                                                       @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.actualizarCalificacion(id, req, yo);
    }

    @DeleteMapping("/calificaciones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar una calificación (PROFESOR asignado, ADMIN)")
    public void eliminarCalificacion(@PathVariable Long id, @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        service.eliminarCalificacion(id, yo);
    }

    @PostMapping("/asistencias")
    @Operation(summary = "Pasar lista de una clase (PROFESOR asignado, ADMIN)")
    public List<AsistenciaResponse> registrarAsistencia(@Valid @RequestBody AsistenciaRequest req,
                                                        @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.registrarAsistencia(req, yo);
    }

    @GetMapping("/estudiante/cursos")
    @Operation(summary = "Mis cursos con promedio, estado y % de asistencia (ESTUDIANTE)")
    public List<ResumenCursoEstudianteResponse> misCursos(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.misCursos(yo);
    }

    @GetMapping("/estudiante/calificaciones")
    @Operation(summary = "Mis calificaciones (ESTUDIANTE)")
    public List<CalificacionResponse> misCalificaciones(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.misCalificaciones(yo);
    }

    @GetMapping("/estudiante/asistencias")
    @Operation(summary = "Mi asistencia (ESTUDIANTE)")
    public List<AsistenciaResponse> misAsistencias(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.misAsistencias(yo);
    }

    @GetMapping("/reportes/academico")
    @Operation(summary = "Reporte académico consolidado por curso (DIRECTOR, COORDINADOR, ADMIN)")
    public ReporteGeneralResponse reporte() {
        return service.reporteGeneral();
    }
}

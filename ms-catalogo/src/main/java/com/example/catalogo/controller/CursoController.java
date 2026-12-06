package com.example.catalogo.controller;

import com.example.catalogo.dto.AsignarProfesorRequest;
import com.example.catalogo.dto.CursoRequest;
import com.example.catalogo.dto.StockResponse;
import com.example.catalogo.model.Curso;
import com.example.catalogo.security.UsuarioActual;
import com.example.catalogo.service.CursoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Cursos", description = "Catálogo de cursos (productos). Lectura pública; escritura solo ADMIN")
public class CursoController {
    private final CursoService service;

    public CursoController(CursoService service) {
        this.service = service;
    }

    @GetMapping("/cursos")
    @Operation(summary = "Listar cursos (opcional: ?categoria=Tecnología)")
    public List<Curso> listar(@RequestParam(required = false) String categoria) {
        return service.listar(categoria);
    }

    @GetMapping("/cursos/ofertas")
    @Operation(summary = "Listar cursos en oferta")
    public List<Curso> ofertas() {
        return service.ofertas();
    }

    @GetMapping("/cursos/stock")
    @Operation(summary = "Cupos disponibles de cada curso (ADMIN, VENDEDOR)")
    public List<StockResponse> stock() {
        return service.stock();
    }

    @GetMapping("/cursos/stock-critico")
    @Operation(summary = "Cursos con stock igual o inferior a su stock crítico (ADMIN, VENDEDOR)")
    public List<StockResponse> stockCritico() {
        return service.stockCritico();
    }

    @GetMapping("/cursos/{codigo}")
    @Operation(summary = "Obtener el detalle de un curso")
    public Curso detalle(@PathVariable String codigo) {
        return service.buscar(codigo);
    }

    @PostMapping("/cursos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un curso (ADMIN)")
    public Curso crear(@Valid @RequestBody CursoRequest req) {
        return service.crear(req);
    }

    @PutMapping("/cursos/{codigo}")
    @Operation(summary = "Actualizar un curso (ADMIN)")
    public Curso actualizar(@PathVariable String codigo, @Valid @RequestBody CursoRequest req) {
        return service.actualizar(codigo, req);
    }

    @DeleteMapping("/cursos/{codigo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un curso sin ventas (ADMIN)")
    public void eliminar(@PathVariable String codigo) {
        service.eliminar(codigo);
    }

    @PutMapping("/cursos/{codigo}/profesor")
    @Operation(summary = "Asignar profesor a un curso (COORDINADOR, ADMIN)")
    public Curso asignarProfesor(@PathVariable String codigo, @Valid @RequestBody AsignarProfesorRequest req) {
        return service.asignarProfesor(codigo, req.profesorId());
    }

    @GetMapping("/profesor/cursos")
    @Operation(summary = "Cursos asignados al profesor autenticado (PROFESOR)")
    public List<Curso> misCursosComoProfesor(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.cursosDelProfesor(yo.id(), yo.email());
    }
}

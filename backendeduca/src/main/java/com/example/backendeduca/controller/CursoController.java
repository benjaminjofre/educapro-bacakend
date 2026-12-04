package com.example.backendeduca.controller;

import com.example.backendeduca.dto.CursoRequest;
import com.example.backendeduca.dto.StockResponse;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.service.CursoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cursos")
@Tag(name = "Cursos", description = "Catálogo de cursos (productos). Lectura pública; escritura solo ADMIN")
public class CursoController {
    private final CursoService service;

    public CursoController(CursoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar cursos (opcional: ?categoria=Tecnología)")
    public List<Curso> listar(@RequestParam(required = false) String categoria) {
        return service.listar(categoria);
    }

    @GetMapping("/ofertas")
    @Operation(summary = "Listar cursos en oferta")
    public List<Curso> ofertas() {
        return service.ofertas();
    }

    @GetMapping("/stock")
    @Operation(summary = "Cupos disponibles de cada curso (ADMIN, VENDEDOR)")
    public List<StockResponse> stock() {
        return service.stock();
    }

    @GetMapping("/stock-critico")
    @Operation(summary = "Cursos con stock igual o inferior a su stock crítico (ADMIN, VENDEDOR)")
    public List<StockResponse> stockCritico() {
        return service.stockCritico();
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener el detalle de un curso")
    public Curso detalle(@PathVariable String codigo) {
        return service.buscar(codigo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un curso (ADMIN)")
    public Curso crear(@Valid @RequestBody CursoRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{codigo}")
    @Operation(summary = "Actualizar un curso (ADMIN)")
    public Curso actualizar(@PathVariable String codigo, @Valid @RequestBody CursoRequest req) {
        return service.actualizar(codigo, req);
    }

    @DeleteMapping("/{codigo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar un curso (ADMIN)")
    public void eliminar(@PathVariable String codigo) {
        service.eliminar(codigo);
    }
}

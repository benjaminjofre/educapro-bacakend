package com.example.catalogo.controller;

import com.example.catalogo.dto.CursoInterno;
import com.example.catalogo.dto.DescuentoStockRequest;
import com.example.catalogo.dto.Resultado;
import com.example.catalogo.service.CursoService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/internal")
public class InternoController {
    private final CursoService service;

    public InternoController(CursoService service) {
        this.service = service;
    }

    @GetMapping("/cursos")
    public List<CursoInterno> cursos() {
        return service.listar(null).stream().map(CursoInterno::de).toList();
    }

    @GetMapping("/cursos/{codigo}")
    public CursoInterno curso(@PathVariable String codigo) {
        return CursoInterno.de(service.buscar(codigo));
    }

    @PostMapping("/stock/descontar")
    public Resultado descontar(@Valid @RequestBody DescuentoStockRequest req) {
        service.descontarStock(req);
        return new Resultado(true);
    }

    @GetMapping("/profesores/{id}/tiene-cursos")
    public Resultado profesorTieneCursos(@PathVariable Long id) {
        return new Resultado(service.profesorTieneCursos(id));
    }
}

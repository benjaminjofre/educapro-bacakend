package com.example.ventas.controller;

import com.example.ventas.dto.Resultado;
import com.example.ventas.service.MatriculaService;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/internal")
public class InternoController {
    private final MatriculaService service;

    public InternoController(MatriculaService service) {
        this.service = service;
    }

    @GetMapping("/matriculas")
    public Map<String, List<Long>> matriculas() {
        return service.todas();
    }

    @GetMapping("/matriculas/curso/{codigo}")
    public List<Long> estudiantesDelCurso(@PathVariable String codigo) {
        return service.estudiantesDelCurso(codigo);
    }

    @GetMapping("/matriculas/estudiante/{id}")
    public List<String> cursosDelEstudiante(@PathVariable Long id) {
        return service.cursosDelEstudiante(id);
    }

    @GetMapping("/matriculas/existe")
    public Resultado estaMatriculado(@RequestParam String curso, @RequestParam Long estudiante) {
        return new Resultado(service.estaMatriculado(curso, estudiante));
    }

    @GetMapping("/usuarios/{id}/tiene-compras")
    public Resultado tieneCompras(@PathVariable Long id) {
        return new Resultado(service.usuarioTieneCompras(id));
    }

    @GetMapping("/cursos/{codigo}/tiene-ventas")
    public Resultado tieneVentas(@PathVariable String codigo) {
        return new Resultado(service.cursoTieneVentas(codigo));
    }
}

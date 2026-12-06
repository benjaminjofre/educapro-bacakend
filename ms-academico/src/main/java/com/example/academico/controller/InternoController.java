package com.example.academico.controller;

import com.example.academico.dto.Resultado;
import com.example.academico.dto.Tasa;
import com.example.academico.service.AcademicoService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/internal")
public class InternoController {
    private final AcademicoService service;

    public InternoController(AcademicoService service) {
        this.service = service;
    }

    @GetMapping("/tasa-aprobacion")
    public Tasa tasaAprobacion() {
        return new Tasa(service.tasaAprobacionGlobal());
    }

    @GetMapping("/usuarios/{id}/tiene-registros")
    public Resultado tieneRegistros(@PathVariable Long id) {
        return new Resultado(service.tieneRegistros(id));
    }
}

package com.example.backendeduca.controller;

import com.example.backendeduca.dto.ApiResponse;
import com.example.backendeduca.dto.InscripcionRequest;
import com.example.backendeduca.dto.PagoRequest;
import com.example.backendeduca.model.Inscripcion;
import com.example.backendeduca.service.InscripcionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Inscripciones", description = "Inscripción, pago y órdenes")
public class InscripcionController {
    private final InscripcionService service;

    public InscripcionController(InscripcionService service) {
        this.service = service;
    }

    @GetMapping("/inscripciones")
    public List<Inscripcion> listar() {
        return service.listar();
    }

    @GetMapping("/inscripciones/{id}")
    public Inscripcion detalle(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping("/inscribir")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Inscripcion> inscribir(@Valid @RequestBody InscripcionRequest req) {
        return new ApiResponse<>("Inscripción registrada", service.inscribir(req));
    }

    @PostMapping("/pagar")
    public ApiResponse<Inscripcion> pagar(@Valid @RequestBody PagoRequest req) {
        return new ApiResponse<>("Pago completado con éxito", service.pagar(req.rut()));
    }
}
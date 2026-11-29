package com.example.backendeduca.controller;

import com.example.backendeduca.dto.*;
import com.example.backendeduca.service.BoletaService;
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
@Tag(name = "Boletas e inscripciones", description = "Matrícula, pago y consulta de órdenes")
public class BoletaController {
    private final BoletaService service;

    public BoletaController(BoletaService service) {
        this.service = service;
    }

    @PostMapping("/inscribir")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Inscribirse en un curso (genera una boleta PENDIENTE)")
    public ApiResponse<BoletaResponse> inscribir(@Valid @RequestBody InscripcionRequest req,
                                                 @Parameter(hidden = true) Authentication auth) {
        return new ApiResponse<>("Inscripción registrada", service.inscribir(auth.getName(), req));
    }

    @PostMapping("/pagar")
    @Operation(summary = "Pagar la inscripción pendiente de un RUT (boleta PAGADA)")
    public ApiResponse<BoletaResponse> pagar(@Valid @RequestBody PagoRequest req,
                                             @Parameter(hidden = true) Authentication auth) {
        boolean esAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return new ApiResponse<>("Pago completado con éxito",
                service.pagar(req.rut(), auth.getName(), esAdmin));
    }

    @GetMapping("/boletas")
    @Operation(summary = "Listar órdenes (ADMIN, VENDEDOR)")
    public List<BoletaResponse> listar() {
        return service.listar();
    }

    @GetMapping("/boletas/{id}")
    @Operation(summary = "Detalle de una orden (ADMIN, VENDEDOR)")
    public BoletaResponse detalle(@PathVariable Long id) {
        return service.buscar(id);
    }
}
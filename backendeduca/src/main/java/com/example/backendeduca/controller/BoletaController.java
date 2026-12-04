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
@Tag(name = "Boletas y compras", description = "Checkout del carrito, pago, historial y consulta de órdenes")
public class BoletaController {
    private final BoletaService service;

    public BoletaController(BoletaService service) {
        this.service = service;
    }

    @PostMapping("/inscribir")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "[Legado] Inscribirse en un curso (genera una boleta PENDIENTE)")
    public ApiResponse<BoletaResponse> inscribir(@Valid @RequestBody InscripcionRequest req,
                                                 @Parameter(hidden = true) Authentication auth) {
        return new ApiResponse<>("Inscripción registrada", service.inscribir(auth.getName(), req));
    }

    @PostMapping("/pagar")
    @Operation(summary = "[Legado] Pagar la inscripción pendiente de un RUT (boleta PAGADA)")
    public ApiResponse<BoletaResponse> pagar(@Valid @RequestBody PagoRequest req,
                                             @Parameter(hidden = true) Authentication auth) {
        return new ApiResponse<>("Pago completado con éxito",
                service.pagar(req.rut(), auth.getName(), esAdmin(auth)));
    }

    // ---------- Checkout con carrito ----------

    @PostMapping("/boletas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Checkout: crea una boleta PENDIENTE con los ítems del carrito (ESTUDIANTE, ADMIN)")
    public ApiResponse<BoletaResponse> comprar(@Valid @RequestBody CompraRequest req,
                                               @Parameter(hidden = true) Authentication auth) {
        return new ApiResponse<>("Orden creada", service.comprar(auth.getName(), req));
    }

    @PostMapping("/boletas/{id}/pagar")
    @Operation(summary = "Pagar una boleta: queda PAGADA o RECHAZADA (ESTUDIANTE dueño, ADMIN)")
    public ApiResponse<BoletaResponse> pagarBoleta(@PathVariable Long id,
                                                   @Parameter(hidden = true) Authentication auth) {
        BoletaResponse r = service.pagarBoleta(id, auth.getName(), esAdmin(auth));
        String msg = r.pagado() ? "Pago completado con éxito" : "No se pudo realizar el pago";
        return new ApiResponse<>(msg, r);
    }

    @GetMapping("/boletas/mias")
    @Operation(summary = "Historial de compras del usuario autenticado")
    public List<BoletaResponse> mias(@Parameter(hidden = true) Authentication auth) {
        return service.misBoletas(auth.getName());
    }

    // ---------- Consultas para el panel (ADMIN, VENDEDOR) ----------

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

    private static boolean esAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
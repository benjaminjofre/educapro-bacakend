package com.example.ventas.controller;

import com.example.ventas.dto.*;
import com.example.ventas.security.UsuarioActual;
import com.example.ventas.service.BoletaService;
import com.example.ventas.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Boletas y compras", description = "Checkout del carrito, pago, historial, órdenes e indicadores")
public class BoletaController {
    private final BoletaService service;
    private final StatsService stats;

    public BoletaController(BoletaService service, StatsService stats) {
        this.service = service;
        this.stats = stats;
    }

    @PostMapping("/inscribir")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "[Legado] Inscribirse en un curso (genera una boleta PENDIENTE)")
    public ApiResponse<BoletaResponse> inscribir(@Valid @RequestBody InscripcionRequest req,
                                                 @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return new ApiResponse<>("Inscripción registrada", service.inscribir(yo, req));
    }

    @PostMapping("/pagar")
    @Operation(summary = "[Legado] Pagar la inscripción pendiente de un RUT (boleta PAGADA)")
    public ApiResponse<BoletaResponse> pagar(@Valid @RequestBody PagoRequest req,
                                             @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return new ApiResponse<>("Pago completado con éxito", service.pagar(req.rut(), yo));
    }

    @PostMapping("/boletas")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Checkout: crea una boleta PENDIENTE con los ítems del carrito (ESTUDIANTE, ADMIN)")
    public ApiResponse<BoletaResponse> comprar(@Valid @RequestBody CompraRequest req,
                                               @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return new ApiResponse<>("Orden creada", service.comprar(yo, req));
    }

    @PostMapping("/boletas/{id}/pagar")
    @Operation(summary = "Pagar una boleta: queda PAGADA o RECHAZADA (ESTUDIANTE dueño, ADMIN)")
    public ApiResponse<BoletaResponse> pagarBoleta(@PathVariable Long id,
                                                   @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        BoletaResponse r = service.pagarBoleta(id, yo);
        String msg = r.pagado() ? "Pago completado con éxito" : "No se pudo realizar el pago";
        return new ApiResponse<>(msg, r);
    }

    @GetMapping("/boletas/mias")
    @Operation(summary = "Historial de compras del usuario autenticado")
    public List<BoletaResponse> mias(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.misBoletas(yo);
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

    @GetMapping("/stats")
    @Tag(name = "Estadísticas")
    @Operation(summary = "Indicadores del dashboard (ADMIN)")
    public StatsResponse estadisticas() {
        return stats.obtener();
    }
}

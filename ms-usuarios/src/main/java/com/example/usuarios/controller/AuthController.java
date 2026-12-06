package com.example.usuarios.controller;

import com.example.usuarios.dto.*;
import com.example.usuarios.security.UsuarioActual;
import com.example.usuarios.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticación", description = "Registro, inicio de sesión y renovación de tokens (JWT)")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un cliente (rol ESTUDIANTE)")
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return service.registrar(req);
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión: devuelve token de acceso y refresh token")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return service.login(req);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar el token de acceso usando el refresh token")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return service.refrescar(req.refreshToken());
    }

    @GetMapping("/me")
    @Operation(summary = "Datos del usuario autenticado (restaurar sesión al recargar)")
    public UsuarioResponse me(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        return service.yo(yo.email());
    }
}

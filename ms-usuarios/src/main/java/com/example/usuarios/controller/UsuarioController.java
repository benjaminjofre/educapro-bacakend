package com.example.usuarios.controller;

import com.example.usuarios.dto.UsuarioRequest;
import com.example.usuarios.dto.UsuarioResponse;
import com.example.usuarios.security.UsuarioActual;
import com.example.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Usuarios", description = "Mantenedor de usuarios (ADMIN) y lista de profesores")
public class UsuarioController {
    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/usuarios")
    @Operation(summary = "Listar usuarios (ADMIN)")
    public List<UsuarioResponse> listar() {
        return service.listar();
    }

    @GetMapping("/usuarios/{id}")
    @Operation(summary = "Detalle de un usuario (ADMIN)")
    public UsuarioResponse detalle(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear usuario con cualquier rol (ADMIN)")
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest req) {
        return service.crear(req);
    }

    @PutMapping("/usuarios/{id}")
    @Operation(summary = "Actualizar usuario (password opcional: vacío = se conserva) (ADMIN)")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/usuarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar usuario sin compras, cursos ni registros académicos (ADMIN)")
    public void eliminar(@PathVariable Long id, @Parameter(hidden = true) @AuthenticationPrincipal UsuarioActual yo) {
        service.eliminar(id, yo.email());
    }

    @GetMapping("/profesores")
    @Operation(summary = "Listar profesores (COORDINADOR, ADMIN)")
    public List<UsuarioResponse> profesores() {
        return service.profesores();
    }
}

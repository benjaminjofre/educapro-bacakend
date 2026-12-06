package com.example.usuarios.controller;

import com.example.usuarios.dto.Total;
import com.example.usuarios.dto.UsuarioResponse;
import com.example.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Hidden;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/internal/usuarios")
public class InternoController {
    private final UsuarioService service;

    public InternoController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public UsuarioResponse porId(@PathVariable Long id) {
        return service.buscar(id);
    }

    @GetMapping
    public List<UsuarioResponse> varios(@RequestParam List<Long> ids) {
        return service.buscarVarios(ids);
    }

    @GetMapping("/por-email")
    public UsuarioResponse porEmail(@RequestParam String email) {
        return service.buscarPorEmail(email);
    }

    @GetMapping("/total")
    public Total total() {
        return new Total(service.total());
    }
}

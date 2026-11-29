package com.example.backendeduca.service;

import com.example.backendeduca.dto.*;
import com.example.backendeduca.model.Rol;
import com.example.backendeduca.model.Usuario;
import com.example.backendeduca.repository.UsuarioRepository;
import com.example.backendeduca.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UsuarioRepository repo, PasswordEncoder encoder, JwtService jwt) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthResponse registrar(RegisterRequest req) {
        String email = req.email().toLowerCase();
        if (repo.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
        }
        Usuario u = new Usuario();
        u.setNombre(req.nombre());
        u.setEmail(email);
        u.setPassword(encoder.encode(req.password()));
        u.setRol(Rol.ESTUDIANTE);   // el registro público SIEMPRE crea estudiantes
        repo.save(u);
        return respuesta(u);
    }

    public AuthResponse login(LoginRequest req) {
        Usuario u = repo.findByEmail(req.email().toLowerCase())
                .filter(x -> encoder.matches(req.password(), x.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return respuesta(u);
    }

    private AuthResponse respuesta(Usuario u) {
        return new AuthResponse(jwt.generar(u), u.getNombre(), u.getEmail(), u.getRol().name());
    }
}
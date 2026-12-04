package com.example.backendeduca.service;

import com.example.backendeduca.dto.*;
import com.example.backendeduca.model.Rol;
import com.example.backendeduca.model.Usuario;
import com.example.backendeduca.repository.UsuarioRepository;
import com.example.backendeduca.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

    @Transactional
    public AuthResponse registrar(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        String run = req.run().trim().toUpperCase();
        if (repo.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
        }
        if (repo.existsByRun(run)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El RUN ya está registrado");
        }
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(req.nombre().trim());
        u.setApellidos(req.apellidos().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(req.password()));
        u.setFechaNacimiento(req.fechaNacimiento());
        u.setRegion(req.region());
        u.setComuna(req.comuna());
        u.setDireccion(req.direccion().trim());
        u.setRol(Rol.ESTUDIANTE);   // el registro público SIEMPRE crea clientes (rol ESTUDIANTE)
        repo.save(u);
        return respuesta(u);
    }

    public AuthResponse login(LoginRequest req) {
        Usuario u = repo.findByEmail(req.email().trim().toLowerCase())
                .filter(x -> encoder.matches(req.password(), x.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return respuesta(u);
    }

    /**
     * Renovación de tokens: recibe un refresh token válido y entrega un par nuevo.
     * El rol se vuelve a leer desde la BD, así un cambio de rol o una cuenta eliminada
     * se reflejan en la siguiente renovación.
     */
    public AuthResponse refrescar(String refreshToken) {
        String email;
        try {
            email = jwt.leerRefresh(refreshToken).getSubject();
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido o expirado");
        }
        Usuario u = repo.findByEmail(email).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El usuario ya no existe"));
        return respuesta(u);
    }

    /** Usuario de la sesión actual (permite restaurar la sesión al recargar la página). */
    public UsuarioResponse yo(String email) {
        return repo.findByEmail(email).map(UsuarioResponse::de).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El usuario ya no existe"));
    }

    private AuthResponse respuesta(Usuario u) {
        return new AuthResponse(jwt.generar(u), jwt.generarRefresh(u),
                u.getNombre(), u.getEmail(), u.getRol().name());
    }
}

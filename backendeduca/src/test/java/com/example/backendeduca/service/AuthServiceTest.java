package com.example.backendeduca.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.backendeduca.dto.AuthResponse;
import com.example.backendeduca.dto.LoginRequest;
import com.example.backendeduca.dto.RegisterRequest;
import com.example.backendeduca.model.Rol;
import com.example.backendeduca.model.Usuario;
import com.example.backendeduca.repository.UsuarioRepository;
import com.example.backendeduca.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UsuarioRepository repo;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;
    @InjectMocks AuthService service;

    private Usuario usuario(String email, String hash, Rol rol) {
        Usuario u = new Usuario();
        u.setNombre("Ana");
        u.setEmail(email);
        u.setPassword(hash);
        u.setRol(rol);
        return u;
    }

    private RegisterRequest registro(String run, String email) {
        return new RegisterRequest(run, "Ana", "Pérez Soto", email, "secreto1",
                null, "Región Metropolitana", "Santiago", "Av. Siempre Viva 123");
    }

    @Test
    void registrar_siempreCreaEstudianteConClaveCifradaYCorreoEnMinusculas() {
        when(encoder.encode("secreto1")).thenReturn("HASH");
        when(jwt.generar(any(Usuario.class))).thenReturn("TOKEN");
        when(jwt.generarRefresh(any(Usuario.class))).thenReturn("REFRESH");

        AuthResponse r = service.registrar(registro("20000003k", "Ana@Gmail.COM"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repo).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertEquals(Rol.ESTUDIANTE, guardado.getRol());
        assertEquals("ana@gmail.com", guardado.getEmail());
        assertEquals("20000003K", guardado.getRun());
        assertEquals("Pérez Soto", guardado.getApellidos());
        assertEquals("HASH", guardado.getPassword());
        assertNotEquals("secreto1", guardado.getPassword());
        assertEquals("TOKEN", r.token());
        assertEquals("REFRESH", r.refreshToken());
        assertEquals("ESTUDIANTE", r.rol());
    }

    @Test
    void registrar_runYaRegistrado_lanza409() {
        when(repo.existsByRun("20000003K")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrar(registro("20000003K", "ana@gmail.com")));

        assertEquals(HttpStatus.CONFLICT.value(), ex.getStatusCode().value());
        verify(repo, never()).save(any());
    }

    @Test
    void registrar_correoYaRegistrado_lanza409() {
        when(repo.existsByEmail("ana@gmail.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrar(registro("20000003K", "ana@gmail.com")));

        assertEquals(HttpStatus.CONFLICT.value(), ex.getStatusCode().value());
        verify(repo, never()).save(any());
    }

    @Test
    void login_credencialesCorrectas_devuelveTokenYRol() {
        Usuario u = usuario("admin@educapro.cl", "HASH", Rol.ADMIN);
        when(repo.findByEmail("admin@educapro.cl")).thenReturn(Optional.of(u));
        when(encoder.matches("admin123", "HASH")).thenReturn(true);
        when(jwt.generar(u)).thenReturn("TOKEN");

        AuthResponse r = service.login(new LoginRequest("admin@educapro.cl", "admin123"));

        assertEquals("TOKEN", r.token());
        assertEquals("ADMIN", r.rol());
    }

    @Test
    void login_claveIncorrecta_lanza401() {
        Usuario u = usuario("admin@educapro.cl", "HASH", Rol.ADMIN);
        when(repo.findByEmail("admin@educapro.cl")).thenReturn(Optional.of(u));
        when(encoder.matches("mala", "HASH")).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("admin@educapro.cl", "mala")));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), ex.getStatusCode().value());
        verify(jwt, never()).generar(any());
    }

    @Test
    void login_correoInexistente_lanza401() {
        when(repo.findByEmail("nadie@educapro.cl")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.login(new LoginRequest("nadie@educapro.cl", "x")));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), ex.getStatusCode().value());
    }

    // ---------- renovación de token ----------

    @Test
    void refrescar_tokenValido_devuelveNuevoParDeTokensConRolActual() {
        Usuario u = usuario("admin@educapro.cl", "HASH", Rol.ADMIN);
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("admin@educapro.cl");
        when(jwt.leerRefresh("REFRESH")).thenReturn(claims);
        when(repo.findByEmail("admin@educapro.cl")).thenReturn(Optional.of(u));
        when(jwt.generar(u)).thenReturn("NUEVO");
        when(jwt.generarRefresh(u)).thenReturn("NUEVO-REFRESH");

        AuthResponse r = service.refrescar("REFRESH");

        assertEquals("NUEVO", r.token());
        assertEquals("NUEVO-REFRESH", r.refreshToken());
        assertEquals("ADMIN", r.rol());
    }

    @Test
    void refrescar_tokenExpiradoOInvalido_lanza401() {
        when(jwt.leerRefresh("MALO")).thenThrow(new ExpiredJwtException(null, null, "expirado"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.refrescar("MALO"));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), ex.getStatusCode().value());
    }

    @Test
    void refrescar_usuarioEliminado_lanza401() {
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn("borrado@gmail.com");
        when(jwt.leerRefresh("REFRESH")).thenReturn(claims);
        when(repo.findByEmail("borrado@gmail.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.refrescar("REFRESH"));

        assertEquals(HttpStatus.UNAUTHORIZED.value(), ex.getStatusCode().value());
    }
}

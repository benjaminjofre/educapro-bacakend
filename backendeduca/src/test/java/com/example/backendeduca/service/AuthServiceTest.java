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

    @Test
    void registrar_siempreCreaEstudianteConClaveCifradaYCorreoEnMinusculas() {
        when(encoder.encode("secreto1")).thenReturn("HASH");
        when(jwt.generar(any(Usuario.class))).thenReturn("TOKEN");

        AuthResponse r = service.registrar(new RegisterRequest("Ana", "Ana@Correo.CL", "secreto1"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repo).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertEquals(Rol.ESTUDIANTE, guardado.getRol());
        assertEquals("ana@correo.cl", guardado.getEmail());
        assertEquals("HASH", guardado.getPassword());
        assertNotEquals("secreto1", guardado.getPassword());
        assertEquals("TOKEN", r.token());
        assertEquals("ESTUDIANTE", r.rol());
    }

    @Test
    void registrar_correoYaRegistrado_lanza409() {
        when(repo.existsByEmail("ana@correo.cl")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.registrar(new RegisterRequest("Ana", "ana@correo.cl", "secreto1")));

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
}
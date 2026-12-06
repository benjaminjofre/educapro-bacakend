package com.example.usuarios.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.usuarios.cliente.ServiciosCliente;
import com.example.usuarios.dto.UsuarioRequest;
import com.example.usuarios.dto.UsuarioResponse;
import com.example.usuarios.model.Rol;
import com.example.usuarios.model.Usuario;
import com.example.usuarios.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {
    @Mock UsuarioRepository repo;
    @Mock ServiciosCliente servicios;
    @Mock PasswordEncoder encoder;
    @InjectMocks UsuarioService service;

    private UsuarioRequest req(String email, String password, Rol rol) {
        return new UsuarioRequest("20000003k", "Ana", "Pérez", email, password, null, rol,
                "Región Metropolitana", "Santiago", "Av. Siempre Viva 123");
    }

    private Usuario existente(Long id, String email) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail(email);
        u.setPassword("HASH-VIEJO");
        u.setRol(Rol.ESTUDIANTE);
        return u;
    }

    private void assertEstado(HttpStatus esperado, ResponseStatusException ex) {
        assertEquals(esperado.value(), ex.getStatusCode().value());
    }

    @Test
    void crear_ok_normalizaCorreoYRunYCifraClave() {
        when(encoder.encode("clave1")).thenReturn("HASH");
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        UsuarioResponse r = service.crear(req("Ana@DUOC.cl", "clave1", Rol.VENDEDOR));

        assertEquals("ana@duoc.cl", r.email());
        assertEquals("20000003K", r.run());
        assertEquals("VENDEDOR", r.rol());
        verify(repo).save(argThat(u -> "HASH".equals(u.getPassword())));
    }

    @Test
    void crear_sinClave_lanza400() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(req("ana@duoc.cl", null, Rol.ESTUDIANTE)));
        assertEstado(HttpStatus.BAD_REQUEST, ex);
        verify(repo, never()).save(any());
    }

    @Test
    void crear_correoDeOtroUsuario_lanza409() {
        when(repo.findByEmail("ana@duoc.cl")).thenReturn(Optional.of(existente(9L, "ana@duoc.cl")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.crear(req("ana@duoc.cl", "clave1", Rol.ESTUDIANTE)));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(repo, never()).save(any());
    }

    @Test
    void actualizar_sinClave_conservaLaAnteriorYPermiteMismoCorreo() {
        Usuario u = existente(1L, "ana@duoc.cl");
        when(repo.findById(1L)).thenReturn(Optional.of(u));
        when(repo.findByEmail("ana@duoc.cl")).thenReturn(Optional.of(u));
        when(repo.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        UsuarioResponse r = service.actualizar(1L, req("ana@duoc.cl", null, Rol.ADMIN));

        assertEquals("ADMIN", r.rol());
        assertEquals("HASH-VIEJO", u.getPassword());
        verify(encoder, never()).encode(any());
    }

    @Test
    void actualizar_inexistente_lanza404() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.actualizar(99L, req("ana@duoc.cl", null, Rol.ADMIN)));

        assertEstado(HttpStatus.NOT_FOUND, ex);
    }

    @Test
    void eliminar_propiaCuenta_lanza409() {
        when(repo.findById(1L)).thenReturn(Optional.of(existente(1L, "admin@educapro.cl")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(1L, "admin@educapro.cl"));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(repo, never()).delete(any());
    }

    @Test
    void eliminar_conCompras_lanza409() {
        when(repo.findById(2L)).thenReturn(Optional.of(existente(2L, "ana@duoc.cl")));
        when(servicios.tieneCompras(2L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(2L, "admin@educapro.cl"));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(repo, never()).delete(any());
    }

    @Test
    void eliminar_ok() {
        Usuario u = existente(2L, "ana@duoc.cl");
        when(repo.findById(2L)).thenReturn(Optional.of(u));
        when(servicios.tieneCompras(2L)).thenReturn(false);

        service.eliminar(2L, "admin@educapro.cl");

        verify(repo).delete(u);
    }

    @Test
    void eliminar_profesorConCursosAsignados_lanza409() {
        Usuario profe = existente(3L, "profe@duoc.cl");
        profe.setRol(Rol.PROFESOR);
        when(repo.findById(3L)).thenReturn(Optional.of(profe));
        when(servicios.tieneCompras(3L)).thenReturn(false);
        when(servicios.tieneCursosAsignados(3L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(3L, "admin@educapro.cl"));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(repo, never()).delete(any());
    }

    @Test
    void eliminar_conRegistrosAcademicos_lanza409() {
        when(repo.findById(4L)).thenReturn(Optional.of(existente(4L, "alumno@duoc.cl")));
        when(servicios.tieneCompras(4L)).thenReturn(false);
        when(servicios.tieneRegistrosAcademicos(4L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(4L, "admin@educapro.cl"));

        assertEstado(HttpStatus.CONFLICT, ex);
        verify(repo, never()).delete(any());
    }

    @Test
    void eliminar_siOtroServicioNoResponde_noBorraNada() {
        when(repo.findById(5L)).thenReturn(Optional.of(existente(5L, "x@duoc.cl")));
        when(servicios.tieneCompras(5L)).thenThrow(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de ventas no está disponible"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(5L, "admin@educapro.cl"));

        assertEstado(HttpStatus.SERVICE_UNAVAILABLE, ex);
        verify(repo, never()).delete(any());
    }
}

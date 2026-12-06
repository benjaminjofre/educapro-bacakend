package com.example.usuarios.security;

import static org.junit.jupiter.api.Assertions.*;

import com.example.usuarios.model.Rol;
import com.example.usuarios.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SECRET = "clave-de-pruebas-de-al-menos-32-caracteres-xx";

    private Usuario admin() {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Ana");
        u.setApellidos("Pérez");
        u.setEmail("admin@educapro.cl");
        u.setRol(Rol.ADMIN);
        return u;
    }

    @Test
    void generarYLeer_devuelveCorreoYRol() {
        JwtService jwt = new JwtService(SECRET, 3_600_000);

        Claims claims = jwt.leer(jwt.generar(admin()));

        assertEquals("admin@educapro.cl", claims.getSubject());
        assertEquals("ADMIN", claims.get("rol", String.class));
        assertEquals(1L, claims.get("uid", Number.class).longValue());
        assertEquals("Ana Pérez", claims.get("nombre", String.class));
    }

    @Test
    void leer_tokenManipulado_lanzaExcepcion() {
        JwtService jwt = new JwtService(SECRET, 3_600_000);
        String token = jwt.generar(admin());

        assertThrows(JwtException.class, () -> jwt.leer(token + "x"));
    }

    @Test
    void leer_tokenExpirado_lanzaExpiredJwtException() {
        JwtService jwt = new JwtService(SECRET, -1000);

        String token = jwt.generar(admin());

        assertThrows(ExpiredJwtException.class, () -> jwt.leer(token));
    }

    @Test
    void leer_tokenFirmadoConOtraClave_lanzaExcepcion() {
        String token = new JwtService("otra-clave-distinta-de-al-menos-32-caracteres-yy", 3_600_000)
                .generar(admin());

        assertThrows(JwtException.class, () -> new JwtService(SECRET, 3_600_000).leer(token));
    }

    @Test
    void refreshToken_noSirveComoTokenDeAcceso() {
        JwtService jwt = new JwtService(SECRET, 3_600_000);
        String refresh = jwt.generarRefresh(admin());

        assertThrows(JwtException.class, () -> jwt.leerAcceso(refresh));
        assertEquals("admin@educapro.cl", jwt.leerRefresh(refresh).getSubject());
    }

    @Test
    void tokenDeAcceso_noSirveParaRenovar() {
        JwtService jwt = new JwtService(SECRET, 3_600_000);
        String acceso = jwt.generar(admin());

        assertThrows(JwtException.class, () -> jwt.leerRefresh(acceso));
        assertEquals("ADMIN", jwt.leerAcceso(acceso).get("rol", String.class));
    }
}

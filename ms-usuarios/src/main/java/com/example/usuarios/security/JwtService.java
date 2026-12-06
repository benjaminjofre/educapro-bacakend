package com.example.usuarios.security;

import com.example.usuarios.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    public static final String TIPO_ACCESO = "access";
    public static final String TIPO_REFRESCO = "refresh";
    private static final long REFRESCO_POR_DEFECTO_MS = 7L * 24 * 60 * 60 * 1000;

    private final SecretKey key;
    private final long expirationMs;
    private final long refreshExpirationMs;

    @Autowired
    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-ms}") long expirationMs,
                      @Value("${app.jwt.refresh-expiration-ms:604800000}") long refreshExpirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    public JwtService(String secret, long expirationMs) {
        this(secret, expirationMs, REFRESCO_POR_DEFECTO_MS);
    }

    public String generar(Usuario u) {
        return construir(u, TIPO_ACCESO, expirationMs);
    }

    public String generarRefresh(Usuario u) {
        return construir(u, TIPO_REFRESCO, refreshExpirationMs);
    }

    private String construir(Usuario u, String tipo, long duracionMs) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(u.getEmail())
                .claim("uid", u.getId())
                .claim("rol", u.getRol().name())
                .claim("nombre", u.getNombreCompleto())
                .claim("tipo", tipo)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + duracionMs))
                .signWith(key)
                .compact();
    }

    public Claims leer(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public Claims leerAcceso(String token) {
        Claims c = leer(token);
        if (TIPO_REFRESCO.equals(c.get("tipo", String.class))) {
            throw new JwtException("Se esperaba un token de acceso");
        }
        return c;
    }

    public Claims leerRefresh(String token) {
        Claims c = leer(token);
        if (!TIPO_REFRESCO.equals(c.get("tipo", String.class))) {
            throw new JwtException("Se esperaba un token de refresco");
        }
        return c;
    }
}

package com.example.academico.support;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public final class Tokens {
    public static final String SECRETO = "clave-de-pruebas-de-al-menos-32-caracteres-xx";
    public static final String CLAVE_INTERNA = "clave-interna-de-pruebas";

    private Tokens() {}

    public static String bearer(long id, String email, String rol) {
        return "Bearer " + Jwts.builder()
                .subject(email)
                .claim("uid", id)
                .claim("rol", rol)
                .claim("nombre", "Usuario " + id)
                .claim("tipo", "access")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}

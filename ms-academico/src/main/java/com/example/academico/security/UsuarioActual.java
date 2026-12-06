package com.example.academico.security;

import java.security.Principal;

public record UsuarioActual(Long id, String email, String rol, String nombre) implements Principal {
    @Override
    public String getName() {
        return email;
    }

    public boolean es(String... roles) {
        for (String r : roles) {
            if (r.equals(rol)) return true;
        }
        return false;
    }
}

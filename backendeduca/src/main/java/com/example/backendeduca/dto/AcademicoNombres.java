package com.example.backendeduca.dto;

import com.example.backendeduca.model.Usuario;

final class AcademicoNombres {
    private AcademicoNombres() {}

    static String completo(Usuario u) {
        String n = u.getNombre() == null ? "" : u.getNombre();
        return u.getApellidos() == null ? n : (n + " " + u.getApellidos()).trim();
    }
}

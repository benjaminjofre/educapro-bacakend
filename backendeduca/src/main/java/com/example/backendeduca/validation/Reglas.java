package com.example.backendeduca.validation;

/** Reglas de negocio compartidas por los DTO (Anexo 1, "Utilización y validación"). */
public final class Reglas {
    private Reglas() {}

    /** Solo correos @duoc.cl, @profesor.duoc.cl y @gmail.com. */
    public static final String CORREO_PERMITIDO =
            "^[A-Za-z0-9._%+-]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$";

    public static final String MSG_CORREO =
            "solo se permiten correos @duoc.cl, @profesor.duoc.cl y @gmail.com";

    public static final String MSG_CLAVE = "la contraseña debe tener entre 4 y 10 caracteres";
}

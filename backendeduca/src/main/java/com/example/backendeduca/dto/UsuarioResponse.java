package com.example.backendeduca.dto;

import com.example.backendeduca.model.Usuario;
import java.time.LocalDate;

/** Datos públicos de un usuario: nunca expone la contraseña. */
public record UsuarioResponse(
        Long id,
        String run,
        String nombre,
        String apellidos,
        String email,
        LocalDate fechaNacimiento,
        String region,
        String comuna,
        String direccion,
        String rol
) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getRun(), u.getNombre(), u.getApellidos(), u.getEmail(),
                u.getFechaNacimiento(), u.getRegion(), u.getComuna(), u.getDireccion(), u.getRol().name());
    }
}

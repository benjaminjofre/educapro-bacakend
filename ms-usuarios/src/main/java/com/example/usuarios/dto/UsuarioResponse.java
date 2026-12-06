package com.example.usuarios.dto;

import com.example.usuarios.model.Usuario;
import java.time.LocalDate;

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
        String rol,
        String nombreCompleto
) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getRun(), u.getNombre(), u.getApellidos(), u.getEmail(),
                u.getFechaNacimiento(), u.getRegion(), u.getComuna(), u.getDireccion(), u.getRol().name(),
                u.getNombreCompleto());
    }
}

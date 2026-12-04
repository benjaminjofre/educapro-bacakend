package com.example.backendeduca.dto;

import com.example.backendeduca.validation.Reglas;
import com.example.backendeduca.validation.Rut;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** Registro público: mismas reglas que "crear usuario" del administrador, pero sin elegir rol. */
public record RegisterRequest(
        @NotBlank @Rut @Size(min = 7, max = 9) String run,
        @NotBlank @Size(max = 50) String nombre,
        @NotBlank @Size(max = 100) String apellidos,
        @NotBlank @Size(max = 100)
        @Pattern(regexp = Reglas.CORREO_PERMITIDO, flags = Pattern.Flag.CASE_INSENSITIVE,
                message = Reglas.MSG_CORREO) String email,
        @NotBlank @Size(min = 4, max = 10, message = Reglas.MSG_CLAVE) String password,
        @Past LocalDate fechaNacimiento,
        @Size(max = 100) String region,
        @Size(max = 100) String comuna,
        @NotBlank @Size(max = 300) String direccion
) {}

package com.example.backendeduca.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * El dominio del correo y el largo de la clave se validan al CREAR la cuenta;
 * aquí solo se exige formato, para no bloquear cuentas existentes.
 */
public record LoginRequest(
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank String password
) {}

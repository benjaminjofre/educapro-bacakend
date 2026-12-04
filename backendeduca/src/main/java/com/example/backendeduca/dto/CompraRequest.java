package com.example.backendeduca.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record CompraRequest(
        @NotBlank @Size(max = 50) String nombre,
        @NotBlank @Size(max = 100) String apellidos,
        @NotBlank @Email @Size(max = 100) String email,
        @Size(max = 20) String telefono,
        @NotBlank @Size(max = 300) String direccion,
        @NotBlank @Size(max = 100) String region,
        @NotBlank @Size(max = 100) String comuna,
        @Size(max = 500) String indicaciones,
        @NotEmpty(message = "el carrito está vacío") List<@Valid Item> items
) {
    public record Item(@NotBlank String codigo, @Min(1) int cantidad) {}
}

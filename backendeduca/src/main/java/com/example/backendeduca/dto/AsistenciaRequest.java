package com.example.backendeduca.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record AsistenciaRequest(
        @NotBlank String cursoCodigo,
        @NotNull @PastOrPresent LocalDate fecha,
        @NotEmpty List<@Valid Registro> registros
) {
    public record Registro(@NotNull Long estudianteId, boolean presente) {}
}

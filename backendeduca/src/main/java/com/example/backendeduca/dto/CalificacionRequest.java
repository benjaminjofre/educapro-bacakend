package com.example.backendeduca.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

/** Nota en escala chilena: 1.0 a 7.0 (aprobado desde 4.0). */
public record CalificacionRequest(
        @NotBlank String cursoCodigo,
        @NotNull Long estudianteId,
        @NotBlank @Size(max = 100) String evaluacion,
        @NotNull @DecimalMin(value = "1.0", message = "la nota mínima es 1.0")
        @DecimalMax(value = "7.0", message = "la nota máxima es 7.0") Double nota,
        @PastOrPresent LocalDate fecha
) {}

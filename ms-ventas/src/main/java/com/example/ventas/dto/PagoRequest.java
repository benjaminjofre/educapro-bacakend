package com.example.ventas.dto;

import jakarta.validation.constraints.NotBlank;

public record PagoRequest(@NotBlank String rut) {}
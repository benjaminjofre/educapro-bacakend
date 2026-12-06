package com.example.catalogo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record DescuentoStockRequest(@NotEmpty List<@Valid Item> items) {
    public record Item(@NotBlank String codigo, @Min(1) int cantidad) {}
}

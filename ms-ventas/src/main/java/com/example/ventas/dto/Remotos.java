package com.example.ventas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

public final class Remotos {
    private Remotos() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Curso(String codigo, String nombre, int precioVigente, int disponible, boolean critico) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Usuario(Long id, String run, String email, String nombreCompleto) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Total(long total) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Tasa(Double tasa) {}

    public record DescuentoStock(List<Item> items) {
        public record Item(String codigo, int cantidad) {}
    }
}

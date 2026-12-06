package com.example.academico.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public final class Remotos {
    private Remotos() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Curso(String codigo, String nombre, String area, String profesor, Long profesorId,
                        String profesorEmail) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Usuario(Long id, String run, String email, String rol, String nombreCompleto) {}
}

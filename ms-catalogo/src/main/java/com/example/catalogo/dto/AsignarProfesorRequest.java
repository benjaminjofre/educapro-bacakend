package com.example.catalogo.dto;

import jakarta.validation.constraints.NotNull;

public record AsignarProfesorRequest(@NotNull Long profesorId) {}

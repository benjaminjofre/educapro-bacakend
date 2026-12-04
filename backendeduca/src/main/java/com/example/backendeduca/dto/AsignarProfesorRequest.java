package com.example.backendeduca.dto;

import jakarta.validation.constraints.NotNull;

public record AsignarProfesorRequest(@NotNull Long profesorId) {}

package com.example.backendeduca.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank String nombre,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6) String password
) {}
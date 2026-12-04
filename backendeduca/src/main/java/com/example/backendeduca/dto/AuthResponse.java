package com.example.backendeduca.dto;

public record AuthResponse(String token, String refreshToken, String nombre, String email, String rol) {}

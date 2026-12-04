package com.example.backendeduca.dto;

/**
 * token: JWT de acceso (va en el header Authorization: Bearer ...).
 * refreshToken: JWT de larga duración, solo sirve para POST /api/v1/auth/refresh.
 */
public record AuthResponse(String token, String refreshToken, String nombre, String email, String rol) {}

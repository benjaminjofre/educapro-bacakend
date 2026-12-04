package com.example.backendeduca.dto;

public record StatsResponse(
        int totalMatriculas,
        String tasaAprobacion,
        String tiempoCertificacion,
        long ventasTotales,
        long boletasPagadas,
        long boletasPendientes,
        long boletasRechazadas,
        long totalUsuarios,
        long totalCursos,
        long cursosStockCritico
) {}

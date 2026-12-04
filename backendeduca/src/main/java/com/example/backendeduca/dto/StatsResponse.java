package com.example.backendeduca.dto;

/**
 * Indicadores del dashboard administrador.
 * totalMatriculas / tasaAprobacion / tiempoCertificacion se mantienen por compatibilidad con el frontend.
 */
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

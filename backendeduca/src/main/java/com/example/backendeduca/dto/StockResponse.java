package com.example.backendeduca.dto;

/** Cupos (stock) de un curso: totalAnual menos los cupos ya vendidos en boletas PAGADAS. */
public record StockResponse(String codigo, String nombre, int stockTotal, int vendidos,
                            int disponible, Integer stockCritico, boolean critico) {}

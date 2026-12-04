package com.example.backendeduca.dto;

public record StockResponse(String codigo, String nombre, int stockTotal, int vendidos,
                            int disponible, Integer stockCritico, boolean critico) {}

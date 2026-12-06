package com.example.catalogo.dto;

import com.example.catalogo.model.Curso;

public record CursoInterno(String codigo, String nombre, String area, String profesor, Long profesorId,
                           String profesorEmail, int precio, int precioVigente, int totalAnual, int disponible,
                           Integer stockCritico, boolean critico) {
    public static CursoInterno de(Curso c) {
        boolean critico = c.getStockCritico() != null && c.getDisponible() <= c.getStockCritico();
        return new CursoInterno(c.getCodigo(), c.getNombre(), c.getArea(), c.getProfesor(), c.getProfesorId(),
                c.getProfesorEmail(), c.getPrecio(), c.getPrecioVigente(), c.getTotalAnual(), c.getDisponible(),
                c.getStockCritico(), critico);
    }
}

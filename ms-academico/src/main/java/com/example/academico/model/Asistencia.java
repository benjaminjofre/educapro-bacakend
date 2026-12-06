package com.example.academico.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "asistencia",
        uniqueConstraints = @UniqueConstraint(columnNames = {"estudiante_id", "producto_codigo", "fecha"}))
public class Asistencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "estudiante_id", nullable = false)
    private Long estudianteId;

    @Column(name = "producto_codigo", nullable = false, length = 20)
    private String cursoCodigo;

    @Column(nullable = false)
    private LocalDate fecha;

    private boolean presente;

    @Column(name = "registrada_por_id")
    private Long registradaPorId;

    public Long getId() { return id; }
    public Long getEstudianteId() { return estudianteId; }
    public void setEstudianteId(Long estudianteId) { this.estudianteId = estudianteId; }
    public String getCursoCodigo() { return cursoCodigo; }
    public void setCursoCodigo(String cursoCodigo) { this.cursoCodigo = cursoCodigo; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public boolean isPresente() { return presente; }
    public void setPresente(boolean presente) { this.presente = presente; }
    public Long getRegistradaPorId() { return registradaPorId; }
    public void setRegistradaPorId(Long registradaPorId) { this.registradaPorId = registradaPorId; }
}

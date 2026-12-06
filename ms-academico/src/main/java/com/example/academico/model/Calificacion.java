package com.example.academico.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "calificacion")
public class Calificacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "estudiante_id", nullable = false)
    private Long estudianteId;

    @Column(name = "producto_codigo", nullable = false, length = 20)
    private String cursoCodigo;

    @Column(nullable = false, length = 100)
    private String evaluacion;

    @Column(nullable = false)
    private double nota;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "registrada_por_id")
    private Long registradaPorId;

    @Column(length = 150)
    private String registradaPorNombre;

    public Long getId() { return id; }
    public Long getEstudianteId() { return estudianteId; }
    public void setEstudianteId(Long estudianteId) { this.estudianteId = estudianteId; }
    public String getCursoCodigo() { return cursoCodigo; }
    public void setCursoCodigo(String cursoCodigo) { this.cursoCodigo = cursoCodigo; }
    public String getEvaluacion() { return evaluacion; }
    public void setEvaluacion(String evaluacion) { this.evaluacion = evaluacion; }
    public double getNota() { return nota; }
    public void setNota(double nota) { this.nota = nota; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public Long getRegistradaPorId() { return registradaPorId; }
    public void setRegistradaPorId(Long registradaPorId) { this.registradaPorId = registradaPorId; }
    public String getRegistradaPorNombre() { return registradaPorNombre; }
    public void setRegistradaPorNombre(String registradaPorNombre) { this.registradaPorNombre = registradaPorNombre; }
}

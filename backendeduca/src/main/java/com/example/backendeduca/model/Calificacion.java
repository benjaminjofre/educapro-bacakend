package com.example.backendeduca.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Nota (escala chilena 1.0 a 7.0) de un estudiante en una evaluación de un curso. */
@Entity
@Table(name = "calificacion")
public class Calificacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estudiante_id")
    private Usuario estudiante;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_codigo")
    private Curso curso;

    @Column(nullable = false, length = 100)
    private String evaluacion;

    @Column(nullable = false)
    private double nota;

    @Column(nullable = false)
    private LocalDate fecha;

    @ManyToOne
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;

    public Long getId() { return id; }
    public Usuario getEstudiante() { return estudiante; }
    public void setEstudiante(Usuario estudiante) { this.estudiante = estudiante; }
    public Curso getCurso() { return curso; }
    public void setCurso(Curso curso) { this.curso = curso; }
    public String getEvaluacion() { return evaluacion; }
    public void setEvaluacion(String evaluacion) { this.evaluacion = evaluacion; }
    public double getNota() { return nota; }
    public void setNota(double nota) { this.nota = nota; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public Usuario getRegistradaPor() { return registradaPor; }
    public void setRegistradaPor(Usuario registradaPor) { this.registradaPor = registradaPor; }
}

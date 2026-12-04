package com.example.backendeduca.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Asistencia de un estudiante a una clase (curso + fecha). Un registro por estudiante, curso y día. */
@Entity
@Table(name = "asistencia",
        uniqueConstraints = @UniqueConstraint(columnNames = {"estudiante_id", "producto_codigo", "fecha"}))
public class Asistencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "estudiante_id")
    private Usuario estudiante;

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_codigo")
    private Curso curso;

    @Column(nullable = false)
    private LocalDate fecha;

    private boolean presente;

    @ManyToOne
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;

    public Long getId() { return id; }
    public Usuario getEstudiante() { return estudiante; }
    public void setEstudiante(Usuario estudiante) { this.estudiante = estudiante; }
    public Curso getCurso() { return curso; }
    public void setCurso(Curso curso) { this.curso = curso; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public boolean isPresente() { return presente; }
    public void setPresente(boolean presente) { this.presente = presente; }
    public Usuario getRegistradaPor() { return registradaPor; }
    public void setRegistradaPor(Usuario registradaPor) { this.registradaPor = registradaPor; }
}

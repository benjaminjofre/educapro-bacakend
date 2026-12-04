package com.example.backendeduca.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

@Entity
@Table(name = "producto")
public class Curso {
    @Id
    @Column(length = 20)
    private String codigo;

    @Column(length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    private String duracion;
    private int cuposSeccion;
    private int totalAnual;
    private String profesor;

    @ManyToOne
    @JoinColumn(name = "profesor_id")
    private Usuario profesorAsignado;
    private int precio;

    private Integer precioOferta;

    private Integer stockCritico;

    @Column(length = 500)
    private String img;

    public Curso() {}

    public Curso(String codigo, String nombre, Categoria categoria, String duracion, int cuposSeccion,
                 int totalAnual, String profesor, int precio, String img) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.categoria = categoria;
        this.duracion = duracion;
        this.cuposSeccion = cuposSeccion;
        this.totalAnual = totalAnual;
        this.profesor = profesor;
        this.precio = precio;
        this.img = img;
    }

    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }

    @JsonIgnore
    public Categoria getCategoria() { return categoria; }

    @JsonProperty("area")
    public String getArea() { return categoria != null ? categoria.getNombre() : null; }

    public String getDuracion() { return duracion; }
    public int getCuposSeccion() { return cuposSeccion; }
    public int getTotalAnual() { return totalAnual; }
    public String getProfesor() { return profesor; }
    public int getPrecio() { return precio; }
    public String getImg() { return img; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getPrecioOferta() { return precioOferta; }
    public void setPrecioOferta(Integer precioOferta) { this.precioOferta = precioOferta; }
    public Integer getStockCritico() { return stockCritico; }

    @JsonIgnore
    public Usuario getProfesorAsignado() { return profesorAsignado; }
    public void setProfesorAsignado(Usuario profesorAsignado) { this.profesorAsignado = profesorAsignado; }
    public void setProfesor(String profesor) { this.profesor = profesor; }

    public Long getProfesorId() { return profesorAsignado != null ? profesorAsignado.getId() : null; }
    public void setStockCritico(Integer stockCritico) { this.stockCritico = stockCritico; }

    public boolean isEnOferta() {
        return precioOferta != null && precioOferta < precio;
    }

    public int getPrecioVigente() {
        return isEnOferta() ? precioOferta : precio;
    }
}
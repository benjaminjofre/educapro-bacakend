package com.example.catalogo.model;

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
    private int vendidos;
    private String profesor;

    private Long profesorId;

    @Column(length = 100)
    private String profesorEmail;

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
    public void setProfesor(String profesor) { this.profesor = profesor; }
    public int getPrecio() { return precio; }
    public String getImg() { return img; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getPrecioOferta() { return precioOferta; }
    public void setPrecioOferta(Integer precioOferta) { this.precioOferta = precioOferta; }
    public Integer getStockCritico() { return stockCritico; }
    public void setStockCritico(Integer stockCritico) { this.stockCritico = stockCritico; }
    public Long getProfesorId() { return profesorId; }
    public void setProfesorId(Long profesorId) { this.profesorId = profesorId; }

    @JsonIgnore
    public String getProfesorEmail() { return profesorEmail; }
    public void setProfesorEmail(String profesorEmail) { this.profesorEmail = profesorEmail; }

    @JsonIgnore
    public int getVendidos() { return vendidos; }
    public void setVendidos(int vendidos) { this.vendidos = vendidos; }

    public int getDisponible() {
        return Math.max(0, totalAnual - vendidos);
    }

    public boolean isEnOferta() {
        return precioOferta != null && precioOferta < precio;
    }

    public int getPrecioVigente() {
        return isEnOferta() ? precioOferta : precio;
    }
}

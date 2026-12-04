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
    private int precio;

    /** Precio rebajado; null = el curso no está en oferta. */
    private Integer precioOferta;

    /** Umbral de alerta: si los cupos disponibles son <= a este valor, el curso está en stock crítico. */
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
    public void setStockCritico(Integer stockCritico) { this.stockCritico = stockCritico; }

    /** true si tiene un precio de oferta menor al precio normal. */
    public boolean isEnOferta() {
        return precioOferta != null && precioOferta < precio;
    }

    /** Precio que se cobra: el de oferta si corresponde, si no el normal. */
    public int getPrecioVigente() {
        return isEnOferta() ? precioOferta : precio;
    }
}
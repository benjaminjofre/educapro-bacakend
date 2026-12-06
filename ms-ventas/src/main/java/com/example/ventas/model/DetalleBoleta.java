package com.example.ventas.model;

import jakarta.persistence.*;

@Entity
@Table(name = "detalle_boleta")
public class DetalleBoleta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "boleta_id")
    private Boleta boleta;

    @Column(name = "producto_codigo", nullable = false, length = 20)
    private String cursoCodigo;

    @Column(length = 100)
    private String cursoNombre;

    private int cantidad;
    private int precioUnitario;
    private int subtotal;

    public DetalleBoleta() {}

    public DetalleBoleta(String cursoCodigo, String cursoNombre, int precioUnitario, int cantidad) {
        this.cursoCodigo = cursoCodigo;
        this.cursoNombre = cursoNombre;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = precioUnitario * cantidad;
    }

    public Long getId() { return id; }
    public Boleta getBoleta() { return boleta; }
    public void setBoleta(Boleta boleta) { this.boleta = boleta; }
    public String getCursoCodigo() { return cursoCodigo; }
    public String getCursoNombre() { return cursoNombre; }
    public int getCantidad() { return cantidad; }
    public int getPrecioUnitario() { return precioUnitario; }
    public int getSubtotal() { return subtotal; }
}

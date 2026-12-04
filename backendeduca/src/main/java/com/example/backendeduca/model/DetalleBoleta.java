package com.example.backendeduca.model;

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

    @ManyToOne(optional = false)
    @JoinColumn(name = "producto_codigo")
    private Curso producto;

    private int cantidad;
    private int precioUnitario;
    private int subtotal;

    public DetalleBoleta() {}

    public DetalleBoleta(Curso producto, int cantidad) {
        this.producto = producto;
        this.cantidad = cantidad;
        this.precioUnitario = producto.getPrecioVigente();   // respeta el precio de oferta
        this.subtotal = this.precioUnitario * cantidad;
    }

    public Long getId() { return id; }
    public Boleta getBoleta() { return boleta; }
    public void setBoleta(Boleta boleta) { this.boleta = boleta; }
    public Curso getProducto() { return producto; }
    public int getCantidad() { return cantidad; }
    public int getPrecioUnitario() { return precioUnitario; }
    public int getSubtotal() { return subtotal; }
}
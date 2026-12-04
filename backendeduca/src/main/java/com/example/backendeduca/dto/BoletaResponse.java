package com.example.backendeduca.dto;

import com.example.backendeduca.model.Boleta;
import com.example.backendeduca.model.EstadoBoleta;
import com.example.backendeduca.model.Usuario;
import java.time.LocalDateTime;
import java.util.List;

public record BoletaResponse(
        Long id,
        LocalDateTime fecha,
        String estado,
        boolean pagado,
        int total,
        String rut,
        String nombre,
        String email,
        String telefono,
        String curso,
        List<Detalle> detalles,
        String direccion,
        String region,
        String comuna,
        String indicaciones,
        String motivoRechazo
) {
    public record Detalle(String codigo, String nombre, int cantidad, int precioUnitario, int subtotal) {}

    public static BoletaResponse de(Boleta b) {
        List<Detalle> detalles = b.getDetalles().stream()
                .map(d -> new Detalle(d.getProducto().getCodigo(), d.getProducto().getNombre(),
                        d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal()))
                .toList();
        String curso = detalles.isEmpty() ? ""
                : detalles.get(0).codigo() + " - " + detalles.get(0).nombre();
        Usuario u = b.getUsuario();
        String email = b.getEmailContacto() != null ? b.getEmailContacto() : (u != null ? u.getEmail() : null);
        return new BoletaResponse(b.getId(), b.getFecha(), b.getEstado().name(),
                b.getEstado() == EstadoBoleta.PAGADA, b.getTotal(), b.getRutAlumno(),
                b.getNombreAlumno() != null ? b.getNombreAlumno() : (u != null ? u.getNombre() : null),
                email, b.getTelefono(), curso, detalles,
                b.getDireccion(), b.getRegion(), b.getComuna(), b.getIndicaciones(), b.getMotivoRechazo());
    }
}

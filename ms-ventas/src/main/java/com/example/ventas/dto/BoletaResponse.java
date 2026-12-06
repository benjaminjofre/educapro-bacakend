package com.example.ventas.dto;

import com.example.ventas.model.Boleta;
import com.example.ventas.model.EstadoBoleta;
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
                .map(d -> new Detalle(d.getCursoCodigo(), d.getCursoNombre(),
                        d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal()))
                .toList();
        String curso = detalles.isEmpty() ? ""
                : detalles.get(0).codigo() + " - " + detalles.get(0).nombre();
        String email = b.getEmailContacto() != null ? b.getEmailContacto() : b.getUsuarioEmail();
        return new BoletaResponse(b.getId(), b.getFecha(), b.getEstado().name(),
                b.getEstado() == EstadoBoleta.PAGADA, b.getTotal(), b.getRutAlumno(), b.getNombreAlumno(),
                email, b.getTelefono(), curso, detalles,
                b.getDireccion(), b.getRegion(), b.getComuna(), b.getIndicaciones(), b.getMotivoRechazo());
    }
}

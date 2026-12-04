package com.example.backendeduca.repository;

import com.example.backendeduca.model.DetalleBoleta;
import com.example.backendeduca.model.EstadoBoleta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Long> {

    /** Suma de las cantidades vendidas de un curso en boletas con el estado indicado. */
    @Query("select coalesce(sum(d.cantidad), 0) from DetalleBoleta d "
            + "where d.producto.codigo = :codigo and d.boleta.estado = :estado")
    long sumarCantidad(@Param("codigo") String codigo, @Param("estado") EstadoBoleta estado);

    boolean existsByProductoCodigoAndBoletaRutAlumnoAndBoletaEstado(
            String codigo, String rutAlumno, EstadoBoleta estado);
}

package com.example.backendeduca.repository;

import com.example.backendeduca.model.DetalleBoleta;
import com.example.backendeduca.model.EstadoBoleta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Long> {
    long countByProductoCodigoAndBoletaEstado(String codigo, EstadoBoleta estado);
    boolean existsByProductoCodigoAndBoletaRutAlumnoAndBoletaEstado(
            String codigo, String rutAlumno, EstadoBoleta estado);
}

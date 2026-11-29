package com.example.backendeduca.repository;

import com.example.backendeduca.model.Boleta;
import com.example.backendeduca.model.EstadoBoleta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {
    long countByEstado(EstadoBoleta estado);
    Optional<Boleta> findFirstByRutAlumnoAndEstadoOrderByIdDesc(String rutAlumno, EstadoBoleta estado);
    List<Boleta> findAllByOrderByIdDesc();
}
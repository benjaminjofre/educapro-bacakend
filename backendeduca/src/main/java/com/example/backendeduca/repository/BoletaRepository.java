package com.example.backendeduca.repository;

import com.example.backendeduca.model.Boleta;
import com.example.backendeduca.model.EstadoBoleta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {
    long countByEstado(EstadoBoleta estado);
    Optional<Boleta> findFirstByRutAlumnoAndEstadoOrderByIdDesc(String rutAlumno, EstadoBoleta estado);
    List<Boleta> findAllByOrderByIdDesc();
    List<Boleta> findByUsuarioEmailOrderByIdDesc(String email);
    boolean existsByUsuarioId(Long usuarioId);

    @Query("select coalesce(sum(b.total), 0) from Boleta b where b.estado = :estado")
    long sumarTotalPorEstado(@Param("estado") EstadoBoleta estado);
}

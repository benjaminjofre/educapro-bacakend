package com.example.backendeduca.repository;

import com.example.backendeduca.model.Asistencia;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {
    Optional<Asistencia> findByEstudianteIdAndCursoCodigoAndFecha(Long estudianteId, String codigo, LocalDate fecha);
    List<Asistencia> findByCursoCodigoOrderByFechaAsc(String codigo);
    List<Asistencia> findByEstudianteEmailOrderByFechaDesc(String email);
    List<Asistencia> findByEstudianteEmailAndCursoCodigo(String email, String codigo);
}

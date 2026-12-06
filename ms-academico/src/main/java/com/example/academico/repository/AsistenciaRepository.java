package com.example.academico.repository;

import com.example.academico.model.Asistencia;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Long> {
    Optional<Asistencia> findByEstudianteIdAndCursoCodigoAndFecha(Long estudianteId, String codigo, LocalDate fecha);
    List<Asistencia> findByCursoCodigoOrderByFechaAsc(String codigo);
    List<Asistencia> findByEstudianteIdOrderByFechaDesc(Long estudianteId);
    List<Asistencia> findByEstudianteIdAndCursoCodigo(Long estudianteId, String codigo);
    boolean existsByEstudianteIdOrRegistradaPorId(Long estudianteId, Long registradaPorId);
}

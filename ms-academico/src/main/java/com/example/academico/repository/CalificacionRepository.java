package com.example.academico.repository;

import com.example.academico.model.Calificacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {
    List<Calificacion> findByCursoCodigoOrderByFechaAscIdAsc(String codigo);
    List<Calificacion> findByEstudianteIdOrderByFechaDescIdDesc(Long estudianteId);
    List<Calificacion> findByEstudianteIdAndCursoCodigo(Long estudianteId, String codigo);
    boolean existsByEstudianteIdOrRegistradaPorId(Long estudianteId, Long registradaPorId);
}

package com.example.backendeduca.repository;

import com.example.backendeduca.model.Calificacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {
    List<Calificacion> findByCursoCodigoOrderByFechaAscIdAsc(String codigo);
    List<Calificacion> findByEstudianteEmailOrderByFechaDescIdDesc(String email);
    List<Calificacion> findByEstudianteEmailAndCursoCodigo(String email, String codigo);
}

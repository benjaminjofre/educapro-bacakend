package com.example.backendeduca.repository;

import com.example.backendeduca.model.Curso;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CursoRepository extends JpaRepository<Curso, String> {
    List<Curso> findAllByOrderByCodigoAsc();
    List<Curso> findByCategoriaNombreIgnoreCaseOrderByCodigoAsc(String categoria);
    boolean existsByCategoriaId(Long categoriaId);
    boolean existsByProfesorAsignadoId(Long profesorId);
    List<Curso> findByProfesorAsignadoEmailOrderByCodigoAsc(String email);

    @Query("select c from Curso c where c.precioOferta is not null and c.precioOferta < c.precio order by c.codigo")
    List<Curso> findEnOferta();
}

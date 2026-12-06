package com.example.catalogo.repository;

import com.example.catalogo.model.Curso;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CursoRepository extends JpaRepository<Curso, String> {
    List<Curso> findAllByOrderByCodigoAsc();
    List<Curso> findByCategoriaNombreIgnoreCaseOrderByCodigoAsc(String categoria);
    boolean existsByCategoriaId(Long categoriaId);
    boolean existsByProfesorId(Long profesorId);
    List<Curso> findByProfesorIdIsNullAndProfesorEmailIsNotNull();

    @Query("select c from Curso c where c.profesorId = :id or lower(c.profesorEmail) = lower(:email) order by c.codigo")
    List<Curso> delProfesor(@Param("id") Long id, @Param("email") String email);

    @Query("select c from Curso c where c.precioOferta is not null and c.precioOferta < c.precio order by c.codigo")
    List<Curso> findEnOferta();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Curso c where c.codigo = :codigo")
    Optional<Curso> bloquear(@Param("codigo") String codigo);
}

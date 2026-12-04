package com.example.backendeduca.repository;

import com.example.backendeduca.model.DetalleBoleta;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.model.EstadoBoleta;
import com.example.backendeduca.model.Usuario;
import java.util.List;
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

    // ---- Matrícula: un estudiante está matriculado si tiene una boleta PAGADA con ese curso ----

    @Query("select u from Usuario u where u.id in (select d.boleta.usuario.id from DetalleBoleta d "
            + "where d.producto.codigo = :codigo and d.boleta.estado = :estado) order by u.id")
    List<Usuario> estudiantesDelCurso(@Param("codigo") String codigo, @Param("estado") EstadoBoleta estado);

    @Query("select c from Curso c where c.codigo in (select d.producto.codigo from DetalleBoleta d "
            + "where d.boleta.usuario.email = :email and d.boleta.estado = :estado) order by c.codigo")
    List<Curso> cursosDelEstudiante(@Param("email") String email, @Param("estado") EstadoBoleta estado);

    @Query("select count(d) > 0 from DetalleBoleta d where d.producto.codigo = :codigo "
            + "and d.boleta.usuario.id = :usuarioId and d.boleta.estado = :estado")
    boolean estaMatriculado(@Param("codigo") String codigo, @Param("usuarioId") Long usuarioId,
                            @Param("estado") EstadoBoleta estado);
}

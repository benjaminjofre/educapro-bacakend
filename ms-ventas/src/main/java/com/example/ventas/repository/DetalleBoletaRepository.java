package com.example.ventas.repository;

import com.example.ventas.model.DetalleBoleta;
import com.example.ventas.model.EstadoBoleta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Long> {
    boolean existsByCursoCodigoAndBoletaRutAlumnoAndBoletaEstado(String codigo, String rutAlumno, EstadoBoleta estado);
    boolean existsByCursoCodigo(String codigo);

    @Query("select distinct d.boleta.usuarioId from DetalleBoleta d "
            + "where d.cursoCodigo = :codigo and d.boleta.estado = :estado and d.boleta.usuarioId is not null")
    List<Long> estudiantesDelCurso(@Param("codigo") String codigo, @Param("estado") EstadoBoleta estado);

    @Query("select distinct d.cursoCodigo from DetalleBoleta d "
            + "where d.boleta.usuarioId = :usuarioId and d.boleta.estado = :estado")
    List<String> cursosDelEstudiante(@Param("usuarioId") Long usuarioId, @Param("estado") EstadoBoleta estado);

    @Query("select distinct d.cursoCodigo, d.boleta.usuarioId from DetalleBoleta d "
            + "where d.boleta.estado = :estado and d.boleta.usuarioId is not null")
    List<Object[]> matriculas(@Param("estado") EstadoBoleta estado);

    @Query("select count(d) > 0 from DetalleBoleta d where d.cursoCodigo = :codigo "
            + "and d.boleta.usuarioId = :usuarioId and d.boleta.estado = :estado")
    boolean estaMatriculado(@Param("codigo") String codigo, @Param("usuarioId") Long usuarioId,
                            @Param("estado") EstadoBoleta estado);
}

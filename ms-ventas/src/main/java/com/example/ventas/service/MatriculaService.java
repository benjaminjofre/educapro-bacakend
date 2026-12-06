package com.example.ventas.service;

import com.example.ventas.model.EstadoBoleta;
import com.example.ventas.repository.BoletaRepository;
import com.example.ventas.repository.DetalleBoletaRepository;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MatriculaService {
    private final DetalleBoletaRepository detalles;
    private final BoletaRepository boletas;

    public MatriculaService(DetalleBoletaRepository detalles, BoletaRepository boletas) {
        this.detalles = detalles;
        this.boletas = boletas;
    }

    public Map<String, List<Long>> todas() {
        Map<String, TreeSet<Long>> agrupado = new TreeMap<>();
        for (Object[] fila : detalles.matriculas(EstadoBoleta.PAGADA)) {
            agrupado.computeIfAbsent((String) fila[0], k -> new TreeSet<>()).add((Long) fila[1]);
        }
        Map<String, List<Long>> resultado = new TreeMap<>();
        agrupado.forEach((curso, ids) -> resultado.put(curso, List.copyOf(ids)));
        return resultado;
    }

    public List<Long> estudiantesDelCurso(String codigo) {
        return detalles.estudiantesDelCurso(codigo, EstadoBoleta.PAGADA).stream().sorted().toList();
    }

    public List<String> cursosDelEstudiante(Long usuarioId) {
        return detalles.cursosDelEstudiante(usuarioId, EstadoBoleta.PAGADA).stream().sorted().toList();
    }

    public boolean estaMatriculado(String codigo, Long usuarioId) {
        return detalles.estaMatriculado(codigo, usuarioId, EstadoBoleta.PAGADA);
    }

    public boolean usuarioTieneCompras(Long usuarioId) {
        return boletas.existsByUsuarioId(usuarioId);
    }

    public boolean cursoTieneVentas(String codigo) {
        return detalles.existsByCursoCodigo(codigo);
    }
}

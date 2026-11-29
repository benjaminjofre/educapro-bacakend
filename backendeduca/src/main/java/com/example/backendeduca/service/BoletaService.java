package com.example.backendeduca.service;

import com.example.backendeduca.dto.BoletaResponse;
import com.example.backendeduca.dto.InscripcionRequest;
import com.example.backendeduca.model.*;
import com.example.backendeduca.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BoletaService {
    private final BoletaRepository boletas;
    private final DetalleBoletaRepository detalles;
    private final CursoRepository cursos;
    private final UsuarioRepository usuarios;

    public BoletaService(BoletaRepository boletas, DetalleBoletaRepository detalles,
                         CursoRepository cursos, UsuarioRepository usuarios) {
        this.boletas = boletas;
        this.detalles = detalles;
        this.cursos = cursos;
        this.usuarios = usuarios;
    }

    @Transactional
    public BoletaResponse inscribir(String emailUsuario, InscripcionRequest req) {
        Usuario usuario = usuarios.findByEmail(emailUsuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        String codigo = extraerCodigo(req.curso());
        Curso curso = cursos.findById(codigo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + codigo));

        if (detalles.existsByProductoCodigoAndBoletaRutAlumnoAndBoletaEstado(
                codigo, req.rut(), EstadoBoleta.PAGADA)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este RUT ya está matriculado en el curso " + codigo);
        }
        if (detalles.countByProductoCodigoAndBoletaEstado(codigo, EstadoBoleta.PAGADA)
                >= curso.getTotalAnual()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El curso " + codigo + " no tiene cupos disponibles");
        }

        // Si ya había una inscripción pendiente para ese RUT, se reutiliza
        Boleta boleta = boletas
                .findFirstByRutAlumnoAndEstadoOrderByIdDesc(req.rut(), EstadoBoleta.PENDIENTE)
                .orElseGet(Boleta::new);

        boleta.getDetalles().clear();
        boleta.setUsuario(usuario);
        boleta.setRutAlumno(req.rut());
        boleta.setNombreAlumno(req.nombre());
        boleta.setTelefono(req.telefono());
        boleta.setEstado(EstadoBoleta.PENDIENTE);
        boleta.agregarDetalle(new DetalleBoleta(curso, 1));
        boleta.setTotal(curso.getPrecio());

        return BoletaResponse.de(boletas.save(boleta));
    }

    @Transactional
    public BoletaResponse pagar(String rut, String emailUsuario, boolean esAdmin) {
        Boleta boleta = boletas
                .findFirstByRutAlumnoAndEstadoOrderByIdDesc(rut, EstadoBoleta.PENDIENTE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay una inscripción pendiente para el RUT " + rut));

        boolean esDueno = boleta.getUsuario() != null
                && boleta.getUsuario().getEmail().equals(emailUsuario);
        if (!esAdmin && !esDueno) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Solo puedes pagar tus propias inscripciones");
        }

        for (DetalleBoleta d : boleta.getDetalles()) {
            long vendidos = detalles.countByProductoCodigoAndBoletaEstado(
                    d.getProducto().getCodigo(), EstadoBoleta.PAGADA);
            if (vendidos >= d.getProducto().getTotalAnual()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El curso " + d.getProducto().getCodigo() + " no tiene cupos disponibles");
            }
        }

        boleta.setEstado(EstadoBoleta.PAGADA);
        boleta.setFecha(LocalDateTime.now());
        return BoletaResponse.de(boletas.save(boleta));
    }

    @Transactional(readOnly = true)
    public List<BoletaResponse> listar() {
        return boletas.findAllByOrderByIdDesc().stream().map(BoletaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public BoletaResponse buscar(Long id) {
        return boletas.findById(id).map(BoletaResponse::de).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Boleta no encontrada: " + id));
    }

    /** "CRS001 - Fundamentos de Programación" -> "CRS001" */
    static String extraerCodigo(String curso) {
        String t = curso.trim();
        int i = t.indexOf(' ');
        return i > 0 ? t.substring(0, i) : t;
    }
}
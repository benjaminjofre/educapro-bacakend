package com.example.backendeduca.service;

import com.example.backendeduca.dto.BoletaResponse;
import com.example.backendeduca.dto.CompraRequest;
import com.example.backendeduca.dto.InscripcionRequest;
import com.example.backendeduca.model.*;
import com.example.backendeduca.repository.*;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
        if (detalles.sumarCantidad(codigo, EstadoBoleta.PAGADA)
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
        DetalleBoleta detalle = new DetalleBoleta(curso, 1);
        boleta.agregarDetalle(detalle);
        boleta.setTotal(detalle.getSubtotal());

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
            long vendidos = detalles.sumarCantidad(d.getProducto().getCodigo(), EstadoBoleta.PAGADA);
            if (vendidos >= d.getProducto().getTotalAnual()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El curso " + d.getProducto().getCodigo() + " no tiene cupos disponibles");
            }
        }

        boleta.setEstado(EstadoBoleta.PAGADA);
        boleta.setFecha(LocalDateTime.now());
        return BoletaResponse.de(boletas.save(boleta));
    }

    // ================= Checkout con carrito (flujo de la Evaluación 2/3) =================

    /**
     * Crea una boleta PENDIENTE con todos los ítems del carrito.
     * Valida que cada curso exista y que haya cupos (stock) suficientes.
     */
    @Transactional
    public BoletaResponse comprar(String emailUsuario, CompraRequest req) {
        Usuario usuario = usuarios.findByEmail(emailUsuario).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        // Agrupa ítems repetidos del carrito: {CRS001:1, CRS001:2} -> {CRS001:3}
        Map<String, Integer> cantidades = new LinkedHashMap<>();
        for (CompraRequest.Item item : req.items()) {
            cantidades.merge(item.codigo().trim(), item.cantidad(), Integer::sum);
        }

        Boleta boleta = new Boleta();
        boleta.setUsuario(usuario);
        boleta.setRutAlumno(usuario.getRun());
        boleta.setNombreAlumno((req.nombre().trim() + " " + req.apellidos().trim()).trim());
        boleta.setEmailContacto(req.email().trim().toLowerCase());
        boleta.setTelefono(req.telefono());
        boleta.setDireccion(req.direccion().trim());
        boleta.setRegion(req.region());
        boleta.setComuna(req.comuna());
        boleta.setIndicaciones(req.indicaciones());
        boleta.setEstado(EstadoBoleta.PENDIENTE);

        int total = 0;
        for (Map.Entry<String, Integer> e : cantidades.entrySet()) {
            Curso curso = cursos.findById(e.getKey()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + e.getKey()));
            long disponible = disponible(curso);
            if (e.getValue() > disponible) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock insuficiente para " + curso.getCodigo() + " (disponible: " + disponible + ")");
            }
            DetalleBoleta d = new DetalleBoleta(curso, e.getValue());
            boleta.agregarDetalle(d);
            total += d.getSubtotal();
        }
        boleta.setTotal(total);
        return BoletaResponse.de(boletas.save(boleta));
    }

    /**
     * Procesa el pago de una boleta PENDIENTE.
     * - Si hay stock para todos los ítems -> PAGADA (vista "compra exitosa").
     * - Si algún curso se quedó sin cupos -> RECHAZADA con motivo (vista "no se pudo realizar el pago").
     */
    @Transactional
    public BoletaResponse pagarBoleta(Long id, String emailUsuario, boolean esAdmin) {
        Boleta boleta = boletas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Boleta no encontrada: " + id));

        boolean esDueno = boleta.getUsuario() != null
                && boleta.getUsuario().getEmail().equals(emailUsuario);
        if (!esAdmin && !esDueno) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes pagar tus propias compras");
        }
        if (boleta.getEstado() != EstadoBoleta.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La boleta ya fue procesada (estado " + boleta.getEstado() + ")");
        }

        for (DetalleBoleta d : boleta.getDetalles()) {
            if (d.getCantidad() > disponible(d.getProducto())) {
                boleta.setEstado(EstadoBoleta.RECHAZADA);
                boleta.setMotivoRechazo("Sin cupos suficientes para " + d.getProducto().getCodigo());
                boleta.setFecha(LocalDateTime.now());
                return BoletaResponse.de(boletas.save(boleta));
            }
        }

        boleta.setEstado(EstadoBoleta.PAGADA);
        boleta.setMotivoRechazo(null);
        boleta.setFecha(LocalDateTime.now());
        return BoletaResponse.de(boletas.save(boleta));
    }

    /** Historial de compras del usuario autenticado. */
    @Transactional(readOnly = true)
    public List<BoletaResponse> misBoletas(String emailUsuario) {
        return boletas.findByUsuarioEmailOrderByIdDesc(emailUsuario).stream().map(BoletaResponse::de).toList();
    }

    private long disponible(Curso curso) {
        return Math.max(0, curso.getTotalAnual() - detalles.sumarCantidad(curso.getCodigo(), EstadoBoleta.PAGADA));
    }

    // ================= Consultas =================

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
package com.example.ventas.service;

import com.example.ventas.cliente.ServiciosCliente;
import com.example.ventas.dto.BoletaResponse;
import com.example.ventas.dto.CompraRequest;
import com.example.ventas.dto.InscripcionRequest;
import com.example.ventas.dto.Remotos;
import com.example.ventas.model.Boleta;
import com.example.ventas.model.DetalleBoleta;
import com.example.ventas.model.EstadoBoleta;
import com.example.ventas.repository.BoletaRepository;
import com.example.ventas.repository.DetalleBoletaRepository;
import com.example.ventas.security.UsuarioActual;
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
    private final ServiciosCliente servicios;

    public BoletaService(BoletaRepository boletas, DetalleBoletaRepository detalles, ServiciosCliente servicios) {
        this.boletas = boletas;
        this.detalles = detalles;
        this.servicios = servicios;
    }

    @Transactional
    public BoletaResponse inscribir(UsuarioActual yo, InscripcionRequest req) {
        String codigo = extraerCodigo(req.curso());
        Remotos.Curso curso = servicios.curso(codigo);

        if (detalles.existsByCursoCodigoAndBoletaRutAlumnoAndBoletaEstado(codigo, req.rut(), EstadoBoleta.PAGADA)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este RUT ya está matriculado en el curso " + codigo);
        }
        if (curso.disponible() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El curso " + codigo + " no tiene cupos disponibles");
        }

        Boleta boleta = boletas
                .findFirstByRutAlumnoAndEstadoOrderByIdDesc(req.rut(), EstadoBoleta.PENDIENTE)
                .orElseGet(Boleta::new);

        boleta.getDetalles().clear();
        boleta.setUsuarioId(yo.id());
        boleta.setUsuarioEmail(yo.email());
        boleta.setRutAlumno(req.rut());
        boleta.setNombreAlumno(req.nombre());
        boleta.setEmailContacto(req.email());
        boleta.setTelefono(req.telefono());
        boleta.setEstado(EstadoBoleta.PENDIENTE);
        DetalleBoleta detalle = new DetalleBoleta(curso.codigo(), curso.nombre(), curso.precioVigente(), 1);
        boleta.agregarDetalle(detalle);
        boleta.setTotal(detalle.getSubtotal());

        return BoletaResponse.de(boletas.save(boleta));
    }

    @Transactional
    public BoletaResponse pagar(String rut, UsuarioActual yo) {
        Boleta boleta = boletas
                .findFirstByRutAlumnoAndEstadoOrderByIdDesc(rut, EstadoBoleta.PENDIENTE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No hay una inscripción pendiente para el RUT " + rut));
        validarDueno(boleta, yo, "Solo puedes pagar tus propias inscripciones");

        servicios.descontarStock(pedido(boleta));
        boleta.setEstado(EstadoBoleta.PAGADA);
        boleta.setFecha(LocalDateTime.now());
        return BoletaResponse.de(boletas.save(boleta));
    }

    @Transactional
    public BoletaResponse comprar(UsuarioActual yo, CompraRequest req) {
        if (yo.id() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token sin identificador de usuario");
        }
        Remotos.Usuario usuario = servicios.usuario(yo.id());

        Map<String, Integer> cantidades = new LinkedHashMap<>();
        for (CompraRequest.Item item : req.items()) {
            cantidades.merge(item.codigo().trim(), item.cantidad(), Integer::sum);
        }

        Boleta boleta = new Boleta();
        boleta.setUsuarioId(usuario.id());
        boleta.setUsuarioEmail(usuario.email());
        boleta.setRutAlumno(usuario.run());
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
            Remotos.Curso curso = servicios.curso(e.getKey());
            if (e.getValue() > curso.disponible()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock insuficiente para " + curso.codigo() + " (disponible: " + curso.disponible() + ")");
            }
            DetalleBoleta d = new DetalleBoleta(curso.codigo(), curso.nombre(), curso.precioVigente(), e.getValue());
            boleta.agregarDetalle(d);
            total += d.getSubtotal();
        }
        boleta.setTotal(total);
        return BoletaResponse.de(boletas.save(boleta));
    }

    @Transactional
    public BoletaResponse pagarBoleta(Long id, UsuarioActual yo) {
        Boleta boleta = boletas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Boleta no encontrada: " + id));
        validarDueno(boleta, yo, "Solo puedes pagar tus propias compras");
        if (boleta.getEstado() != EstadoBoleta.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La boleta ya fue procesada (estado " + boleta.getEstado() + ")");
        }

        try {
            servicios.descontarStock(pedido(boleta));
            boleta.setEstado(EstadoBoleta.PAGADA);
            boleta.setMotivoRechazo(null);
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() != HttpStatus.CONFLICT.value()) throw e;
            boleta.setEstado(EstadoBoleta.RECHAZADA);
            boleta.setMotivoRechazo(e.getReason());
        }
        boleta.setFecha(LocalDateTime.now());
        return BoletaResponse.de(boletas.save(boleta));
    }

    @Transactional(readOnly = true)
    public List<BoletaResponse> misBoletas(UsuarioActual yo) {
        return boletas.findByUsuarioIdOrderByIdDesc(yo.id()).stream().map(BoletaResponse::de).toList();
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

    private static void validarDueno(Boleta boleta, UsuarioActual yo, String mensaje) {
        boolean esDueno = boleta.getUsuarioId() != null && boleta.getUsuarioId().equals(yo.id());
        if (!yo.es("ADMIN") && !esDueno) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, mensaje);
        }
    }

    private static Remotos.DescuentoStock pedido(Boleta boleta) {
        return new Remotos.DescuentoStock(boleta.getDetalles().stream()
                .map(d -> new Remotos.DescuentoStock.Item(d.getCursoCodigo(), d.getCantidad()))
                .toList());
    }

    static String extraerCodigo(String curso) {
        String t = curso.trim();
        int i = t.indexOf(' ');
        return i > 0 ? t.substring(0, i) : t;
    }
}

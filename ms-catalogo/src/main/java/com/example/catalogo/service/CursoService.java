package com.example.catalogo.service;

import com.example.catalogo.cliente.ServiciosCliente;
import com.example.catalogo.dto.CursoRequest;
import com.example.catalogo.dto.DescuentoStockRequest;
import com.example.catalogo.dto.StockResponse;
import com.example.catalogo.dto.UsuarioRemoto;
import com.example.catalogo.model.Categoria;
import com.example.catalogo.model.Curso;
import com.example.catalogo.repository.CategoriaRepository;
import com.example.catalogo.repository.CursoRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CursoService {
    private final CursoRepository repo;
    private final CategoriaRepository categorias;
    private final ServiciosCliente servicios;

    public CursoService(CursoRepository repo, CategoriaRepository categorias, ServiciosCliente servicios) {
        this.repo = repo;
        this.categorias = categorias;
        this.servicios = servicios;
    }

    @Transactional(readOnly = true)
    public List<Curso> listar(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            return repo.findAllByOrderByCodigoAsc();
        }
        return repo.findByCategoriaNombreIgnoreCaseOrderByCodigoAsc(categoria.trim());
    }

    @Transactional(readOnly = true)
    public List<Curso> ofertas() {
        return repo.findEnOferta();
    }

    @Transactional(readOnly = true)
    public Curso buscar(String codigo) {
        return repo.findById(codigo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + codigo));
    }

    @Transactional(readOnly = true)
    public List<StockResponse> stock() {
        return repo.findAllByOrderByCodigoAsc().stream().map(CursoService::stockDe).toList();
    }

    @Transactional(readOnly = true)
    public List<StockResponse> stockCritico() {
        return stock().stream().filter(StockResponse::critico).toList();
    }

    private static StockResponse stockDe(Curso c) {
        boolean critico = c.getStockCritico() != null && c.getDisponible() <= c.getStockCritico();
        return new StockResponse(c.getCodigo(), c.getNombre(), c.getTotalAnual(), c.getVendidos(),
                c.getDisponible(), c.getStockCritico(), critico);
    }

    @Transactional
    public void descontarStock(DescuentoStockRequest req) {
        Map<String, Integer> cantidades = new LinkedHashMap<>();
        for (DescuentoStockRequest.Item item : req.items()) {
            cantidades.merge(item.codigo().trim(), item.cantidad(), Integer::sum);
        }
        for (Map.Entry<String, Integer> e : cantidades.entrySet()) {
            Curso c = repo.bloquear(e.getKey()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + e.getKey()));
            if (e.getValue() > c.getDisponible()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Sin cupos suficientes para " + c.getCodigo());
            }
            c.setVendidos(c.getVendidos() + e.getValue());
        }
    }

    @Transactional
    public Curso crear(CursoRequest r) {
        if (r.codigo() == null || r.codigo().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código es obligatorio");
        }
        if (repo.existsById(r.codigo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un curso con el código " + r.codigo());
        }
        return repo.save(aCurso(r.codigo(), r));
    }

    @Transactional
    public Curso actualizar(String codigo, CursoRequest r) {
        Curso actual = buscar(codigo);
        Curso nuevo = aCurso(codigo, r);
        nuevo.setVendidos(actual.getVendidos());
        nuevo.setProfesorId(actual.getProfesorId());
        nuevo.setProfesorEmail(actual.getProfesorEmail());
        if (actual.getProfesorEmail() != null) {
            nuevo.setProfesor(actual.getProfesor());
        }
        return repo.save(nuevo);
    }

    @Transactional
    public void eliminar(String codigo) {
        Curso c = buscar(codigo);
        if (c.getVendidos() > 0 || servicios.tieneVentas(codigo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el curso tiene boletas asociadas");
        }
        repo.delete(c);
    }

    @Transactional
    public Curso asignarProfesor(String codigo, Long profesorId) {
        Curso curso = buscar(codigo);
        UsuarioRemoto profesor = servicios.usuario(profesorId);
        if (!"PROFESOR".equals(profesor.rol())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El usuario no tiene rol PROFESOR");
        }
        curso.setProfesorId(profesor.id());
        curso.setProfesorEmail(profesor.email());
        curso.setProfesor(profesor.nombreCompleto());
        return repo.save(curso);
    }

    @Transactional(readOnly = true)
    public List<Curso> cursosDelProfesor(Long profesorId, String email) {
        return repo.delProfesor(profesorId, email);
    }

    public boolean profesorTieneCursos(Long profesorId) {
        return repo.existsByProfesorId(profesorId);
    }

    private Curso aCurso(String codigo, CursoRequest r) {
        if (r.precioOferta() != null && r.precioOferta() >= r.precio()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El precio de oferta debe ser menor que el precio normal");
        }
        Categoria categoria = categorias.findByNombre(r.area())
                .orElseGet(() -> categorias.save(new Categoria(r.area())));
        Curso c = new Curso(codigo, r.nombre(), categoria, r.duracion(), r.cuposSeccion(),
                r.totalAnual(), r.profesor(), r.precio(), r.img());
        c.setDescripcion(r.descripcion());
        c.setPrecioOferta(r.precioOferta());
        c.setStockCritico(r.stockCritico());
        return c;
    }
}

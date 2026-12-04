package com.example.backendeduca.service;

import com.example.backendeduca.dto.CursoRequest;
import com.example.backendeduca.dto.StockResponse;
import com.example.backendeduca.model.Categoria;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.model.EstadoBoleta;
import com.example.backendeduca.repository.CategoriaRepository;
import com.example.backendeduca.repository.CursoRepository;
import com.example.backendeduca.repository.DetalleBoletaRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CursoService {
    private final CursoRepository repo;
    private final CategoriaRepository categorias;
    private final DetalleBoletaRepository detalles;

    public CursoService(CursoRepository repo, CategoriaRepository categorias, DetalleBoletaRepository detalles) {
        this.repo = repo;
        this.categorias = categorias;
        this.detalles = detalles;
    }

    /** Lista todos los cursos o, si se indica, solo los de una categoría. */
    public List<Curso> listar(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            return repo.findAllByOrderByCodigoAsc();
        }
        return repo.findByCategoriaNombreIgnoreCaseOrderByCodigoAsc(categoria.trim());
    }

    public List<Curso> listar() {
        return listar(null);
    }

    public List<Curso> ofertas() {
        return repo.findEnOferta();
    }

    public Curso buscar(String codigo) {
        return repo.findById(codigo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + codigo));
    }

    /** Cupos disponibles de cada curso. */
    @Transactional(readOnly = true)
    public List<StockResponse> stock() {
        return repo.findAllByOrderByCodigoAsc().stream().map(this::stockDe).toList();
    }

    /** Solo los cursos cuyo stock disponible es igual o inferior a su stock crítico. */
    @Transactional(readOnly = true)
    public List<StockResponse> stockCritico() {
        return stock().stream().filter(StockResponse::critico).toList();
    }

    public int disponible(Curso c) {
        long vendidos = detalles.sumarCantidad(c.getCodigo(), EstadoBoleta.PAGADA);
        return (int) Math.max(0, c.getTotalAnual() - vendidos);
    }

    private StockResponse stockDe(Curso c) {
        int disponible = disponible(c);
        boolean critico = c.getStockCritico() != null && disponible <= c.getStockCritico();
        return new StockResponse(c.getCodigo(), c.getNombre(), c.getTotalAnual(),
                c.getTotalAnual() - disponible, disponible, c.getStockCritico(), critico);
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
        nuevo.setProfesorAsignado(actual.getProfesorAsignado());   // la asignación la gestiona el coordinador
        return repo.save(nuevo);
    }

    @Transactional
    public void eliminar(String codigo) {
        buscar(codigo);
        try {
            repo.deleteById(codigo);
            repo.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el curso tiene boletas asociadas");
        }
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

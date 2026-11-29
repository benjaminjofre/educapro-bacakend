package com.example.backendeduca.service;

import com.example.backendeduca.dto.CursoRequest;
import com.example.backendeduca.model.Categoria;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.repository.CategoriaRepository;
import com.example.backendeduca.repository.CursoRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CursoService {
    private final CursoRepository repo;
    private final CategoriaRepository categorias;

    public CursoService(CursoRepository repo, CategoriaRepository categorias) {
        this.repo = repo;
        this.categorias = categorias;
    }

    public List<Curso> listar() {
        return repo.findAllByOrderByCodigoAsc();
    }

    public Curso buscar(String codigo) {
        return repo.findById(codigo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + codigo));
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
        buscar(codigo);
        return repo.save(aCurso(codigo, r));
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
        Categoria categoria = categorias.findByNombre(r.area())
                .orElseGet(() -> categorias.save(new Categoria(r.area())));
        return new Curso(codigo, r.nombre(), categoria, r.duracion(), r.cuposSeccion(),
                r.totalAnual(), r.profesor(), r.precio(), r.img());
    }
}
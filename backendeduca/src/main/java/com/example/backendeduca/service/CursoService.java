package com.example.backendeduca.service;

import com.example.backendeduca.dto.CursoRequest;
import com.example.backendeduca.model.Curso;
import com.example.backendeduca.repository.CursoRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CursoService {
    private final CursoRepository repo;

    public CursoService(CursoRepository repo) {
        this.repo = repo;
    }

    public List<Curso> listar() {
        return repo.findAllByOrderByCodigoAsc();
    }

    public Curso buscar(String codigo) {
        return repo.findById(codigo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + codigo));
    }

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

    public Curso actualizar(String codigo, CursoRequest r) {
        buscar(codigo);                       
        return repo.save(aCurso(codigo, r));
    }

    public void eliminar(String codigo) {
        buscar(codigo);
        repo.deleteById(codigo);
    }

    private Curso aCurso(String codigo, CursoRequest r) {
        return new Curso(codigo, r.nombre(), r.area(), r.duracion(), r.cuposSeccion(),
                r.totalAnual(), r.profesor(), r.precio(), r.img());
    }
}
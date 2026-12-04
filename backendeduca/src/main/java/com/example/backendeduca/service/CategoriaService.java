package com.example.backendeduca.service;

import com.example.backendeduca.model.Categoria;
import com.example.backendeduca.repository.CategoriaRepository;
import com.example.backendeduca.repository.CursoRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CategoriaService {
    private final CategoriaRepository repo;
    private final CursoRepository cursos;

    public CategoriaService(CategoriaRepository repo, CursoRepository cursos) {
        this.repo = repo;
        this.cursos = cursos;
    }

    public List<Categoria> listar() {
        return repo.findAll(Sort.by("nombre"));
    }

    @Transactional
    public Categoria crear(String nombre) {
        String n = nombre.trim();
        if (repo.findByNombre(n).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La categoría ya existe: " + n);
        }
        return repo.save(new Categoria(n));
    }

    @Transactional
    public Categoria actualizar(Long id, String nombre) {
        Categoria c = obtener(id);
        String n = nombre.trim();
        repo.findByNombre(n).filter(o -> !o.getId().equals(id)).ifPresent(o -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La categoría ya existe: " + n);
        });
        c.setNombre(n);
        return repo.save(c);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria c = obtener(id);
        if (cursos.existsByCategoriaId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: la categoría tiene cursos asociados");
        }
        repo.delete(c);
    }

    private Categoria obtener(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada: " + id));
    }
}

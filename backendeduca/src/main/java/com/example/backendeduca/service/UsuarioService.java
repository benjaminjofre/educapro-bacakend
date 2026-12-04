package com.example.backendeduca.service;

import com.example.backendeduca.dto.UsuarioRequest;
import com.example.backendeduca.dto.UsuarioResponse;
import com.example.backendeduca.model.Usuario;
import com.example.backendeduca.repository.BoletaRepository;
import com.example.backendeduca.repository.CursoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import com.example.backendeduca.repository.UsuarioRepository;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Mantenedor de usuarios del panel administrador (solo ADMIN). */
@Service
public class UsuarioService {
    private final UsuarioRepository repo;
    private final BoletaRepository boletas;
    private final CursoRepository cursos;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repo, BoletaRepository boletas, CursoRepository cursos,
                          PasswordEncoder encoder) {
        this.repo = repo;
        this.boletas = boletas;
        this.cursos = cursos;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return repo.findAll(Sort.by("id")).stream().map(UsuarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return UsuarioResponse.de(obtener(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest r) {
        if (r.password() == null || r.password().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña es obligatoria");
        }
        Usuario u = new Usuario();
        aplicar(u, r);
        return UsuarioResponse.de(repo.save(u));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest r) {
        Usuario u = obtener(id);
        aplicar(u, r);
        return UsuarioResponse.de(repo.save(u));
    }

    @Transactional
    public void eliminar(Long id, String emailSolicitante) {
        Usuario u = obtener(id);
        if (u.getEmail().equalsIgnoreCase(emailSolicitante)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No puedes eliminar tu propia cuenta");
        }
        if (boletas.existsByUsuarioId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el usuario tiene compras asociadas");
        }
        if (cursos.existsByProfesorAsignadoId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el profesor tiene cursos asignados");
        }
        try {
            repo.delete(u);
            repo.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el usuario tiene registros académicos asociados");
        }
    }

    private Usuario obtener(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado: " + id));
    }

    /** Copia los datos del request validando que correo y RUN no pertenezcan a OTRO usuario. */
    private void aplicar(Usuario u, UsuarioRequest r) {
        String email = r.email().trim().toLowerCase();
        String run = r.run().trim().toUpperCase();

        repo.findByEmail(email).filter(o -> !Objects.equals(o.getId(), u.getId())).ifPresent(o -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
        });
        repo.findByRun(run).filter(o -> !Objects.equals(o.getId(), u.getId())).ifPresent(o -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El RUN ya está registrado");
        });

        u.setRun(run);
        u.setNombre(r.nombre().trim());
        u.setApellidos(r.apellidos().trim());
        u.setEmail(email);
        u.setFechaNacimiento(r.fechaNacimiento());
        u.setRol(r.rol());
        u.setRegion(r.region());
        u.setComuna(r.comuna());
        u.setDireccion(r.direccion().trim());
        if (r.password() != null && !r.password().isBlank()) {
            u.setPassword(encoder.encode(r.password()));
        }
    }
}

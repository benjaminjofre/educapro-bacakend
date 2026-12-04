package com.example.backendeduca.repository;

import com.example.backendeduca.model.Rol;
import com.example.backendeduca.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    Optional<Usuario> findByRun(String run);
    boolean existsByEmail(String email);
    boolean existsByRun(String run);
    List<Usuario> findByRolOrderByNombreAsc(Rol rol);
}

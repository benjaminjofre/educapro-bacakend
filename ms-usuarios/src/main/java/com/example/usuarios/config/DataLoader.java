package com.example.usuarios.config;

import com.example.usuarios.model.Rol;
import com.example.usuarios.model.Usuario;
import com.example.usuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataLoader {
    @Bean
    CommandLineRunner cargarUsuarios(UsuarioRepository repo, PasswordEncoder encoder) {
        return args -> {
            crear(repo, encoder, "Administrador", "Demo", "admin@educapro.cl", "admin123", Rol.ADMIN);
            crear(repo, encoder, "Vendedor", "Demo", "vendedor@educapro.cl", "vendedor123", Rol.VENDEDOR);
            crear(repo, encoder, "Estudiante", "Demo", "estudiante@educapro.cl", "estudiante123", Rol.ESTUDIANTE);
            crear(repo, encoder, "Juan", "López", "profesor@educapro.cl", "profesor123", Rol.PROFESOR);
            crear(repo, encoder, "Coordinación", "Demo", "coordinador@educapro.cl", "coord123", Rol.COORDINADOR);
            crear(repo, encoder, "Dirección", "Demo", "director@educapro.cl", "director123", Rol.DIRECTOR);
        };
    }

    private void crear(UsuarioRepository repo, PasswordEncoder encoder, String nombre, String apellidos,
                       String email, String clave, Rol rol) {
        if (repo.existsByEmail(email)) return;
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setEmail(email);
        u.setPassword(encoder.encode(clave));
        u.setRol(rol);
        repo.save(u);
    }
}

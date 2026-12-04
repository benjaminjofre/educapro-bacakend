package com.example.backendeduca.config;

import com.example.backendeduca.model.*;
import com.example.backendeduca.repository.*;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataLoader {

    /** Un solo runner para garantizar el orden: migración -> cursos -> usuarios -> asignación de profesores. */
    @Bean
    CommandLineRunner cargarDatos(MigracionEsquema migracion, CursoRepository cursos,
                                  CategoriaRepository categorias, UsuarioRepository usuarios,
                                  PasswordEncoder encoder) {
        return args -> {
            migracion.ejecutar();
            cargarCursos(cursos, categorias);
            cargarUsuarios(usuarios, encoder);
            asignarProfesorDemo(cursos, usuarios);
        };
    }

    private void asignarProfesorDemo(CursoRepository cursos, UsuarioRepository usuarios) {
        usuarios.findByEmail("profesor@educapro.cl").ifPresent(profesor -> {
            for (String codigo : List.of("CRS001", "CRS002")) {
                cursos.findById(codigo).filter(c -> c.getProfesorAsignado() == null).ifPresent(c -> {
                    c.setProfesorAsignado(profesor);
                    c.setProfesor(profesor.getNombre() + " " + profesor.getApellidos());
                    cursos.save(c);
                });
            }
        });
    }

    private void cargarCursos(CursoRepository repo, CategoriaRepository categorias) {
        if (repo.count() > 0) return;
        Categoria tec = categoria(categorias, "Tecnología");
        Categoria dis = categoria(categorias, "Diseño");
        Categoria mkt = categoria(categorias, "Marketing");
        Categoria ofi = categoria(categorias, "Oficios Técnicos");
        Categoria adm = categoria(categorias, "Administración");

        List<Curso> cursos = List.of(
                new Curso("CRS001", "Fundamentos de Programación", tec, "40 horas", 25, 850, "Juan López", 250000,
                        "https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=500"),
                new Curso("CRS002", "Diseño Gráfico Digital", dis, "35 horas", 20, 600, "María González", 220000,
                        "https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=500"),
                new Curso("CRS003", "Marketing Digital", mkt, "30 horas", 25, 750, "Carlos Soto", 200000,
                        "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=500"),
                new Curso("CRS004", "Electrónica Básica", ofi, "45 horas", 15, 450, "Luis Pérez", 280000,
                        "https://images.unsplash.com/photo-1581092160607-ee22621dd758?w=500"),
                new Curso("CRS005", "Gestión de Proyectos", adm, "35 horas", 20, 550, "Ana Rodríguez", 230000,
                        "https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?w=500")
        );
        String[] descripciones = {
                "Aprende lógica de programación, variables, ciclos y funciones desde cero.",
                "Domina las herramientas de diseño digital para crear piezas gráficas profesionales.",
                "Estrategias de redes sociales, SEO y campañas pagadas para hacer crecer un negocio.",
                "Circuitos, componentes y mediciones básicas para iniciarte en la electrónica.",
                "Planifica, ejecuta y controla proyectos con metodologías tradicionales y ágiles."
        };
        for (int i = 0; i < cursos.size(); i++) {
            cursos.get(i).setDescripcion(descripciones[i]);
            cursos.get(i).setStockCritico(10);
        }
        cursos.get(2).setPrecioOferta(160000);   // Marketing Digital en oferta
        cursos.get(4).setPrecioOferta(190000);   // Gestión de Proyectos en oferta
        repo.saveAll(cursos);
    }

    private void cargarUsuarios(UsuarioRepository repo, PasswordEncoder encoder) {
        crearUsuario(repo, encoder, "Administrador", "admin@educapro.cl", "admin123", Rol.ADMIN);
        crearUsuario(repo, encoder, "Vendedor", "vendedor@educapro.cl", "vendedor123", Rol.VENDEDOR);
        crearUsuario(repo, encoder, "Estudiante Demo", "estudiante@educapro.cl", "estudiante123", Rol.ESTUDIANTE);
        crearUsuario(repo, encoder, "Juan", "profesor@educapro.cl", "profesor123", Rol.PROFESOR);
        crearUsuario(repo, encoder, "Coordinación", "coordinador@educapro.cl", "coord123", Rol.COORDINADOR);
        crearUsuario(repo, encoder, "Dirección", "director@educapro.cl", "director123", Rol.DIRECTOR);
    }

    private Categoria categoria(CategoriaRepository repo, String nombre) {
        return repo.findByNombre(nombre).orElseGet(() -> repo.save(new Categoria(nombre)));
    }

    private void crearUsuario(UsuarioRepository repo, PasswordEncoder encoder,
                              String nombre, String email, String clave, Rol rol) {
        if (repo.existsByEmail(email)) return;
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setApellidos(rol == Rol.PROFESOR ? "López" : "Demo");
        u.setEmail(email);
        u.setPassword(encoder.encode(clave));
        u.setRol(rol);
        repo.save(u);
    }
}
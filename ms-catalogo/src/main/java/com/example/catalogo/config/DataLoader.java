package com.example.catalogo.config;

import com.example.catalogo.cliente.ServiciosCliente;
import com.example.catalogo.dto.UsuarioRemoto;
import com.example.catalogo.model.Categoria;
import com.example.catalogo.model.Curso;
import com.example.catalogo.repository.CategoriaRepository;
import com.example.catalogo.repository.CursoRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataLoader {
    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);
    static final String PROFESOR_DEMO = "profesor@educapro.cl";

    @Bean
    CommandLineRunner cargarCatalogo(CursoRepository cursos, CategoriaRepository categorias,
                                     ServiciosCliente servicios) {
        return args -> {
            cargarCursos(cursos, categorias);
            completarIdsDeProfesor(cursos, servicios);
        };
    }

    private void completarIdsDeProfesor(CursoRepository cursos, ServiciosCliente servicios) {
        for (Curso c : cursos.findByProfesorIdIsNullAndProfesorEmailIsNotNull()) {
            try {
                UsuarioRemoto profesor = servicios.usuarioPorEmail(c.getProfesorEmail());
                if (profesor == null) return;
                c.setProfesorId(profesor.id());
                cursos.save(c);
            } catch (RuntimeException e) {
                log.info("No se pudo obtener el id del profesor {} ({}); se reintentará al reiniciar",
                        c.getProfesorEmail(), e.getMessage());
                return;
            }
        }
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
                new Curso("CRS002", "Diseño Gráfico Digital", dis, "35 horas", 20, 600, "Juan López", 220000,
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
        cursos.get(0).setProfesorEmail(PROFESOR_DEMO);
        cursos.get(1).setProfesorEmail(PROFESOR_DEMO);
        cursos.get(2).setPrecioOferta(160000);
        cursos.get(4).setPrecioOferta(190000);
        repo.saveAll(cursos);
    }

    private Categoria categoria(CategoriaRepository repo, String nombre) {
        return repo.findByNombre(nombre).orElseGet(() -> repo.save(new Categoria(nombre)));
    }
}

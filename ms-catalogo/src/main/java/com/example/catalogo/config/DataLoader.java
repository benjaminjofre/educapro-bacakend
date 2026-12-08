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
            cargarCursosNuevos(cursos, categorias);
            cargarCursosAdicionales(cursos, categorias);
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

    void cargarCursosNuevos(CursoRepository repo, CategoriaRepository categorias) {
        List<String> codigos = List.of("CRS006", "CRS007", "CRS008", "CRS009");
        if (codigos.stream().anyMatch(repo::existsById)) return;
        Categoria tec = categoria(categorias, "Tecnología");
        Categoria dis = categoria(categorias, "Diseño");
        Categoria adm = categoria(categorias, "Administración");

        Curso web = new Curso("CRS006", "Desarrollo Web Full Stack", tec, "60 horas", 25, 500, "Marcela Fuentes", 320000,
                "https://images.unsplash.com/photo-1498050108023-c5249f4df085?w=500");
        web.setDescripcion("Construye aplicaciones web completas con HTML, CSS, JavaScript, React y APIs REST.");
        web.setPrecioOferta(270000);

        Curso ciber = new Curso("CRS007", "Ciberseguridad Básica", tec, "40 horas", 20, 400, "Diego Morales", 290000,
                "https://images.unsplash.com/photo-1550751827-4bd374c3f58b?w=500");
        ciber.setDescripcion("Protege equipos y redes: contraseñas seguras, phishing, cifrado y respaldo de datos.");

        Curso foto = new Curso("CRS008", "Fotografía y Edición Digital", dis, "30 horas", 18, 360, "Camila Reyes", 180000,
                "https://images.unsplash.com/photo-1452587925148-ce544e77e70d?w=500");
        foto.setDescripcion("Composición, luz y manejo de cámara, y edición profesional de tus fotografías.");
        foto.setPrecioOferta(145000);

        Curso conta = new Curso("CRS009", "Contabilidad para Emprendedores", adm, "32 horas", 22, 480, "Andrés Vega", 210000,
                "https://images.unsplash.com/photo-1554224155-6726b3ff858f?w=500");
        conta.setDescripcion("Registra ingresos y gastos, entiende tus impuestos y arma el flujo de caja de tu negocio.");

        List<Curso> nuevos = List.of(web, ciber, foto, conta);
        nuevos.forEach(c -> c.setStockCritico(10));
        repo.saveAll(nuevos);
    }

    void cargarCursosAdicionales(CursoRepository repo, CategoriaRepository categorias) {
        List<String> codigos = List.of("CRS010", "CRS011", "CRS012", "CRS013");
        if (codigos.stream().anyMatch(repo::existsById)) return;
        Categoria idi = categoria(categorias, "Idiomas");
        Categoria tec = categoria(categorias, "Tecnología");
        Categoria ofi = categoria(categorias, "Oficios Técnicos");
        Categoria mkt = categoria(categorias, "Marketing");

        Curso ingles = new Curso("CRS010", "Inglés para el Trabajo", idi, "48 horas", 20, 400, "Patricia Muñoz", 240000,
                "https://images.unsplash.com/photo-1434030216411-0b793f4b4173?w=500");
        ingles.setDescripcion("Conversación, correos y entrevistas en inglés para desenvolverte en tu trabajo.");
        ingles.setPrecioOferta(195000);

        Curso datos = new Curso("CRS011", "Análisis de Datos con Excel", tec, "36 horas", 25, 500, "Rodrigo Castillo", 230000,
                "https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=500");
        datos.setDescripcion("Tablas dinámicas, fórmulas y gráficos para transformar datos en decisiones.");

        Curso electricidad = new Curso("CRS012", "Electricidad Domiciliaria", ofi, "50 horas", 15, 300, "Hernán Toledo", 310000,
                "https://images.unsplash.com/photo-1621905251189-08b45d6a269e?w=500");
        electricidad.setDescripcion("Instalaciones eléctricas seguras en el hogar: circuitos, tableros y normativa vigente.");
        electricidad.setPrecioOferta(255000);

        Curso atencion = new Curso("CRS013", "Atención al Cliente y Ventas", mkt, "28 horas", 25, 450, "Valentina Rojas", 170000,
                "https://images.unsplash.com/photo-1556745757-8d76bdb6984b?w=500");
        atencion.setDescripcion("Técnicas de venta, manejo de reclamos y servicio de excelencia para fidelizar clientes.");

        List<Curso> adicionales = List.of(ingles, datos, electricidad, atencion);
        adicionales.forEach(c -> c.setStockCritico(10));
        repo.saveAll(adicionales);
    }

    private Categoria categoria(CategoriaRepository repo, String nombre) {
        return repo.findByNombre(nombre).orElseGet(() -> repo.save(new Categoria(nombre)));
    }
}

package com.example.gateway;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
class TraduccionRutasTest {
    private static final Map<String, HttpServer> SERVICIOS = new LinkedHashMap<>();

    static {
        for (String nombre : new String[]{"usuarios", "catalogo", "ventas", "academico"}) {
            SERVICIOS.put(nombre, servidorFalso(nombre));
        }
    }

    private static HttpServer servidorFalso(String nombre) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String ruta = exchange.getRequestURI().getRawPath();
                String query = exchange.getRequestURI().getRawQuery();
                String cuerpo = "{\"servicio\":\"" + nombre + "\",\"metodo\":\"" + exchange.getRequestMethod()
                        + "\",\"ruta\":\"" + ruta + (query != null ? "?" + query : "") + "\"}";
                byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void urls(DynamicPropertyRegistry registry) {
        SERVICIOS.forEach((nombre, server) -> registry.add("app.servicios." + nombre,
                () -> "http://127.0.0.1:" + server.getAddress().getPort()));
        registry.add("app.frontend-url", () -> "http://127.0.0.1:1");
    }

    @AfterAll
    static void detener() {
        SERVICIOS.values().forEach(s -> s.stop(0));
    }

    @Autowired private ApplicationContext context;

    private WebTestClient client() {
        return WebTestClient.bindToApplicationContext(context).configureClient()
                .baseUrl("http://localhost:8080").build();
    }

    @ParameterizedTest(name = "{0} {1} -> {2} {3}")
    @CsvSource({
            "POST,   /api/v1/auth/login,                    usuarios,  /auth/login",
            "GET,    /api/v1/auth/me,                       usuarios,  /auth/me",
            "GET,    /api/v1/usuarios,                      usuarios,  /usuarios",
            "DELETE, /api/v1/usuarios/7,                    usuarios,  /usuarios/7",
            "GET,    /api/v1/profesores,                    usuarios,  /profesores",
            "GET,    /api/v1/cursos,                        catalogo,  /cursos",
            "GET,    /api/v1/cursos/CRS001,                 catalogo,  /cursos/CRS001",
            "GET,    /api/v1/cursos/stock-critico,          catalogo,  /cursos/stock-critico",
            "PUT,    /api/v1/cursos/CRS001/profesor,        catalogo,  /cursos/CRS001/profesor",
            "GET,    /api/v1/categorias,                    catalogo,  /categorias",
            "GET,    /api/v1/profesor/cursos,               catalogo,  /profesor/cursos",
            "POST,   /api/v1/boletas,                       ventas,    /boletas",
            "POST,   /api/v1/boletas/5/pagar,               ventas,    /boletas/5/pagar",
            "GET,    /api/v1/boletas/mias,                  ventas,    /boletas/mias",
            "POST,   /api/v1/inscribir,                     ventas,    /inscribir",
            "POST,   /api/v1/pagar,                         ventas,    /pagar",
            "GET,    /api/v1/stats,                         ventas,    /stats",
            "GET,    /api/v1/cursos/CRS001/estudiantes,     academico, /cursos/CRS001/estudiantes",
            "GET,    /api/v1/cursos/CRS001/calificaciones,  academico, /cursos/CRS001/calificaciones",
            "GET,    /api/v1/cursos/CRS001/asistencias,     academico, /cursos/CRS001/asistencias",
            "POST,   /api/v1/calificaciones,                academico, /calificaciones",
            "PUT,    /api/v1/calificaciones/3,              academico, /calificaciones/3",
            "POST,   /api/v1/asistencias,                   academico, /asistencias",
            "GET,    /api/v1/estudiante/cursos,             academico, /estudiante/cursos",
            "GET,    /api/v1/reportes/academico,            academico, /reportes/academico",
            "GET,    /api/v1/docs/usuarios,                 usuarios,  /v3/api-docs",
            "GET,    /api/v1/docs/academico,                academico, /v3/api-docs",
            "GET,    /swagger-ui/index.html,                usuarios,  /swagger-ui/index.html"
    })
    void rutaPublica_seTraduceALaRutaInternaDelMicroservicio(String metodo, String publica,
                                                            String servicio, String interna) {
        client().method(HttpMethod.valueOf(metodo)).uri(publica)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.servicio").isEqualTo(servicio)
                .jsonPath("$.metodo").isEqualTo(metodo)
                .jsonPath("$.ruta").isEqualTo(interna);
    }

    @Test
    void laTraduccionConservaLosParametrosDeConsulta() {
        client().get().uri(java.net.URI.create("/api/v1/cursos?categoria=Dise%C3%B1o"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.servicio").isEqualTo("catalogo")
                .jsonPath("$.ruta").isEqualTo("/cursos?categoria=Dise%C3%B1o");
    }

    // Direcciones que la gente suele escribir para llegar a Swagger: antes caían en la ruta del
    // frontend y devolvían 503 si Vite no estaba corriendo; ahora redirigen a la interfaz de Swagger.
    @ParameterizedTest(name = "{0} redirige a Swagger UI")
    @ValueSource(strings = {"/swagger", "/swagger-ui", "/swagger-ui/", "/docs", "/v3/api-docs", "/api/v1/docs"})
    void atajosDeSwagger_redirigenALaInterfaz(String atajo) {
        client().get().uri(atajo)
                .exchange()
                .expectStatus().isFound()
                .expectHeader().valueEquals("Location", "/swagger-ui/index.html");
    }

    @Test
    void laRespuestaIndicaQueMicroservicioAtendio() {
        client().get().uri("/api/v1/boletas/mias")
                .exchange()
                .expectHeader().valueEquals("X-Servicio", "ms-ventas")
                .expectHeader().valueEquals("X-Gateway", "educapro");
    }

    @Test
    void lasRutasInternasEntreServiciosNoSePublican() {
        client().get().uri("/api/v1/internal/usuarios/1").exchange().expectStatus().isNotFound();
        client().get().uri("/internal/usuarios/1").exchange()
                .expectBody().jsonPath("$.servicio").doesNotExist();
    }

    @Test
    void healthDelGateway_reportaElEstadoDeCadaMicroservicio() {
        client().get().uri("/api/v1/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.estado").isEqualTo("UP")
                .jsonPath("$.servicios.ms-usuarios").isEqualTo("UP")
                .jsonPath("$.servicios.ms-academico").isEqualTo("UP");
    }
}

package com.example.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.BooleanSpec;
import org.springframework.cloud.gateway.route.builder.Buildable;
import org.springframework.cloud.gateway.route.builder.GatewayFilterSpec;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRoutesConfig {
    static final String PREFIJO_PUBLICO = "/api/v1/(?<ruta>.*)";
    static final String RUTA_INTERNA = "/${ruta}";
    static final String SWAGGER_UI = "/swagger-ui/index.html";
    static final String[] ATAJOS_SWAGGER = {
            "/swagger", "/swagger/", "/swagger-ui", "/swagger-ui/", "/docs", "/docs/",
            "/api-docs", "/v3/api-docs", "/api/v1/docs", "/api/v1/docs/", "/api/v1/swagger-ui.html"
    };

    @Bean
    public RouteLocator rutas(RouteLocatorBuilder builder,
                              @Value("${app.servicios.usuarios}") String usuarios,
                              @Value("${app.servicios.catalogo}") String catalogo,
                              @Value("${app.servicios.ventas}") String ventas,
                              @Value("${app.servicios.academico}") String academico,
                              @Value("${app.frontend-url}") String frontend) {
        return builder.routes()
                .route("ms-academico", r -> r.order(1)
                        .path("/api/v1/cursos/*/estudiantes", "/api/v1/cursos/*/calificaciones",
                                "/api/v1/cursos/*/asistencias", "/api/v1/calificaciones/**",
                                "/api/v1/asistencias/**", "/api/v1/estudiante/**", "/api/v1/reportes/**")
                        .filters(f -> traducir(f, "ms-academico"))
                        .uri(academico))
                .route("ms-catalogo", r -> r.order(2)
                        .path("/api/v1/cursos/**", "/api/v1/categorias/**", "/api/v1/profesor/**")
                        .filters(f -> traducir(f, "ms-catalogo"))
                        .uri(catalogo))
                .route("ms-usuarios", r -> r.order(2)
                        .path("/api/v1/auth/**", "/api/v1/usuarios/**", "/api/v1/profesores")
                        .filters(f -> traducir(f, "ms-usuarios"))
                        .uri(usuarios))
                .route("ms-ventas", r -> r.order(2)
                        .path("/api/v1/boletas/**", "/api/v1/inscribir", "/api/v1/pagar", "/api/v1/stats")
                        .filters(f -> traducir(f, "ms-ventas"))
                        .uri(ventas))
                .route("docs-usuarios", r -> documentacion(r.order(3).path("/api/v1/docs/usuarios"), usuarios))
                .route("docs-catalogo", r -> documentacion(r.order(3).path("/api/v1/docs/catalogo"), catalogo))
                .route("docs-ventas", r -> documentacion(r.order(3).path("/api/v1/docs/ventas"), ventas))
                .route("docs-academico", r -> documentacion(r.order(3).path("/api/v1/docs/academico"), academico))
                .route("atajos-swagger", r -> r.order(0)
                        .path(ATAJOS_SWAGGER)
                        .filters(f -> f.redirect(302, SWAGGER_UI))
                        .uri("no://op"))
                .route("swagger-ui", r -> r.order(3)
                        .path("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/swagger-config")
                        .uri(usuarios))
                .route("frontend", r -> r.order(10)
                        .path("/**").and().not(p -> p.path("/api/**"))
                        .uri(frontend))
                .build();
    }

    private static GatewayFilterSpec traducir(GatewayFilterSpec f, String servicio) {
        return f.rewritePath(PREFIJO_PUBLICO, RUTA_INTERNA)
                .addResponseHeader("X-Gateway", "educapro")
                .addResponseHeader("X-Servicio", servicio);
    }

    private static Buildable<Route> documentacion(BooleanSpec ruta, String destino) {
        return ruta.filters(f -> f.setPath("/v3/api-docs")).uri(destino);
    }
}

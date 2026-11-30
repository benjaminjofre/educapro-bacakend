package com.example.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRoutesConfig {

    @Bean
    public RouteLocator rutas(RouteLocatorBuilder builder,
                              @Value("${app.backend-url}") String backendUrl,
                              @Value("${app.frontend-url}") String frontendUrl) {
        return builder.routes()
                .route("backend-api", r -> r.order(1)
                        .path("/api/**", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**")
                        .filters(f -> f.addResponseHeader("X-Gateway", "educapro"))
                        .uri(backendUrl))
                .route("frontend", r -> r.order(2)
                        .path("/**")
                        .uri(frontendUrl))
                .build();
    }
}
package com.example.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
class CorsTest {

    @Autowired private ApplicationContext context;

    private WebTestClient client() {
        return WebTestClient.bindToApplicationContext(context).configureClient()
                .baseUrl("http://localhost:8080").build();
    }

    @Test
    void preflightDesdeElFrontend_esPermitidoConAuthorization() {
        client().method(HttpMethod.OPTIONS).uri("/api/v1/cursos")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization,content-type")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5173");
    }

    @Test
    void preflightDesdeOrigenDesconocido_esRechazado() {
        client().method(HttpMethod.OPTIONS).uri("/api/v1/cursos")
                .header("Origin", "http://sitio-malicioso.com")
                .header("Access-Control-Request-Method", "POST")
                .exchange()
                .expectStatus().isForbidden();
    }
}

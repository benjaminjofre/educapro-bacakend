package com.example.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = {
        "app.servicios.usuarios=http://127.0.0.1:1",
        "app.servicios.catalogo=http://127.0.0.1:1",
        "app.servicios.ventas=http://127.0.0.1:1",
        "app.servicios.academico=http://127.0.0.1:1"
})
class ServicioCaidoTest {
    @Autowired private ApplicationContext context;

    private WebTestClient client() {
        return WebTestClient.bindToApplicationContext(context).configureClient()
                .baseUrl("http://localhost:8080").build();
    }

    @Test
    void microservicioCaido_responde503ConMensajeClaro() {
        client().get().uri("/api/v1/reportes/academico")
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.status").isEqualTo(503)
                .jsonPath("$.message").isEqualTo("El microservicio ms-academico no está disponible");
    }

    @Test
    void healthDelGateway_marcaLosServiciosCaidos() {
        client().get().uri("/api/v1/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.estado").isEqualTo("DEGRADADO")
                .jsonPath("$.servicios.ms-ventas").isEqualTo("DOWN");
    }
}

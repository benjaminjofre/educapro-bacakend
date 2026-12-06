package com.example.gateway.config;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
public class EstadoController {
    private final Map<String, String> servicios = new LinkedHashMap<>();
    private final WebClient web = WebClient.create();

    public EstadoController(@Value("${app.servicios.usuarios}") String usuarios,
                            @Value("${app.servicios.catalogo}") String catalogo,
                            @Value("${app.servicios.ventas}") String ventas,
                            @Value("${app.servicios.academico}") String academico) {
        servicios.put("ms-usuarios", usuarios);
        servicios.put("ms-catalogo", catalogo);
        servicios.put("ms-ventas", ventas);
        servicios.put("ms-academico", academico);
    }

    @GetMapping({"/api/v1/health", "/api/health"})
    public Mono<Map<String, Object>> estado() {
        return Flux.fromIterable(servicios.entrySet())
                .flatMapSequential(e -> web.get().uri(e.getValue() + "/health").retrieve().toBodilessEntity()
                        .map(r -> Map.entry(e.getKey(), "UP"))
                        .timeout(Duration.ofSeconds(2))
                        .onErrorResume(ex -> Mono.just(Map.entry(e.getKey(), "DOWN"))))
                .collectList()
                .map(lista -> {
                    Map<String, String> detalle = new LinkedHashMap<>();
                    lista.forEach(e -> detalle.put(e.getKey(), e.getValue()));
                    Map<String, Object> respuesta = new LinkedHashMap<>();
                    respuesta.put("gateway", "UP");
                    respuesta.put("estado", detalle.containsValue("DOWN") ? "DEGRADADO" : "UP");
                    respuesta.put("servicios", detalle);
                    return respuesta;
                });
    }
}

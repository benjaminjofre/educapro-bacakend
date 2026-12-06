package com.example.academico.cliente;

import com.example.academico.security.ClaveInternaFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

public class ClienteInterno {
    private static final Pattern MENSAJE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final String servicio;
    private final RestClient rest;

    public ClienteInterno(String servicio, String baseUrl, String clave) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.servicio = servicio;
        this.rest = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader(ClaveInternaFilter.HEADER, clave)
                .defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {
                    throw error(res.getStatusCode(), leer(res.getBody().readAllBytes()));
                })
                .build();
    }

    public <T> T get(String uri, Class<T> tipo, Object... vars) {
        return ejecutar(() -> rest.get().uri(uri, vars).retrieve().body(tipo));
    }

    public <T> T get(String uri, ParameterizedTypeReference<T> tipo, Object... vars) {
        return ejecutar(() -> rest.get().uri(uri, vars).retrieve().body(tipo));
    }

    public <T> T post(String uri, Object cuerpo, Class<T> tipo, Object... vars) {
        return ejecutar(() -> rest.post().uri(uri, vars).body(cuerpo).retrieve().body(tipo));
    }

    private <T> T ejecutar(Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de " + servicio + " no está disponible");
        }
    }

    private ResponseStatusException error(HttpStatusCode status, String cuerpo) {
        if (status.value() == 401 || status.value() == 403) {
            return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "El servicio de " + servicio + " rechazó la llamada interna (revisa INTERNAL_KEY)");
        }
        if (status.is5xxServerError()) {
            return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "El servicio de " + servicio + " respondió con un error");
        }
        Matcher m = MENSAJE.matcher(cuerpo);
        String mensaje = m.find() ? m.group(1).replace("\\\"", "\"") : servicio + " respondió " + status.value();
        return new ResponseStatusException(status, mensaje);
    }

    private static String leer(byte[] bytes) throws IOException {
        return new String(bytes, StandardCharsets.UTF_8);
    }
}

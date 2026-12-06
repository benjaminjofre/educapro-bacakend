package com.example.ventas.api;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.ventas.cliente.ServiciosCliente;
import com.example.ventas.dto.Remotos;
import com.example.ventas.support.Tokens;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class VentasApiTest {
    private static final String ADMIN = Tokens.bearer(1, "admin@educapro.cl", "ADMIN");
    private static final String VENDEDOR = Tokens.bearer(2, "vendedor@educapro.cl", "VENDEDOR");
    private static final String ESTUDIANTE = Tokens.bearer(3, "estudiante@educapro.cl", "ESTUDIANTE");
    private static final String OTRO = Tokens.bearer(30, "otro@duoc.cl", "ESTUDIANTE");
    private static final String CLAVE = Tokens.CLAVE_INTERNA;

    @Autowired private WebApplicationContext context;
    @MockitoBean private ServiciosCliente servicios;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(servicios.usuario(anyLong())).thenAnswer(i -> new Remotos.Usuario(i.getArgument(0), "20000003K",
                "alumno" + i.getArgument(0) + "@duoc.cl", "Alumno"));
        when(servicios.curso(anyString())).thenAnswer(i -> {
            String codigo = i.getArgument(0);
            if (codigo.equals("NOEXISTE")) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: NOEXISTE");
            }
            return new Remotos.Curso(codigo, "Curso " + codigo, 200000, 10, false);
        });
    }

    private static String checkout(String codigo, int cantidad) {
        return """
            {"nombre":"Ana","apellidos":"Pérez","email":"ana@duoc.cl","telefono":"912345678",
             "direccion":"Av. Siempre Viva 123","region":"Región Metropolitana","comuna":"Santiago",
             "items":[{"codigo":"%s","cantidad":%d}]}
            """.formatted(codigo, cantidad);
    }

    private Integer crearOrden(String auth, String codigo) throws Exception {
        return JsonPath.read(mvc.perform(post("/boletas").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(checkout(codigo, 1)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.data.id");
    }

    @Test
    void permisos_porRol() throws Exception {
        mvc.perform(get("/boletas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/boletas").header("Authorization", ESTUDIANTE)).andExpect(status().isForbidden());
        mvc.perform(get("/boletas").header("Authorization", VENDEDOR)).andExpect(status().isOk());
        mvc.perform(get("/stats").header("Authorization", VENDEDOR)).andExpect(status().isForbidden());
        mvc.perform(post("/boletas").header("Authorization", VENDEDOR)
                        .contentType(MediaType.APPLICATION_JSON).content(checkout("CRS001", 1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void checkout_pagoEHistorial() throws Exception {
        Integer id = crearOrden(ESTUDIANTE, "CRS001");

        mvc.perform(post("/boletas/" + id + "/pagar").header("Authorization", VENDEDOR))
                .andExpect(status().isForbidden());
        mvc.perform(post("/boletas/" + id + "/pagar").header("Authorization", OTRO))
                .andExpect(status().isForbidden());
        mvc.perform(post("/boletas/" + id + "/pagar").header("Authorization", ESTUDIANTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estado").value("PAGADA"));
        mvc.perform(post("/boletas/" + id + "/pagar").header("Authorization", ESTUDIANTE))
                .andExpect(status().isConflict());

        mvc.perform(get("/boletas/mias").header("Authorization", ESTUDIANTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(id)));
        mvc.perform(get("/boletas/mias").header("Authorization", OTRO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/internal/matriculas/curso/CRS001").header("X-Internal-Key", CLAVE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasItem(3)));
        mvc.perform(get("/internal/matriculas/existe").param("curso", "CRS001").param("estudiante", "3")
                        .header("X-Internal-Key", CLAVE))
                .andExpect(jsonPath("$.resultado").value(true));
        mvc.perform(get("/internal/matriculas/estudiante/3").header("X-Internal-Key", CLAVE))
                .andExpect(jsonPath("$", hasItem("CRS001")));
        mvc.perform(get("/internal/matriculas").header("X-Internal-Key", CLAVE))
                .andExpect(jsonPath("$.CRS001", hasItem(3)));
        mvc.perform(get("/internal/usuarios/3/tiene-compras").header("X-Internal-Key", CLAVE))
                .andExpect(jsonPath("$.resultado").value(true));
        mvc.perform(get("/internal/cursos/CRS001/tiene-ventas").header("X-Internal-Key", CLAVE))
                .andExpect(jsonPath("$.resultado").value(true));
    }

    @Test
    void checkout_carritoVacioOCursoInexistente() throws Exception {
        mvc.perform(post("/boletas").header("Authorization", ESTUDIANTE).contentType(MediaType.APPLICATION_JSON)
                        .content(checkout("CRS001", 1).replaceAll("\"items\":\\[.*]", "\"items\":[]")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/boletas").header("Authorization", ESTUDIANTE).contentType(MediaType.APPLICATION_JSON)
                        .content(checkout("NOEXISTE", 1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Curso no encontrado: NOEXISTE"));
    }

    @Test
    void checkout_sinCuposAlPagar_quedaRechazada() throws Exception {
        Integer id = crearOrden(ESTUDIANTE, "CRS009");
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Sin cupos suficientes para CRS009"))
                .when(servicios).descontarStock(any());

        mvc.perform(post("/boletas/" + id + "/pagar").header("Authorization", ESTUDIANTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("No se pudo realizar el pago"))
                .andExpect(jsonPath("$.data.estado").value("RECHAZADA"))
                .andExpect(jsonPath("$.data.motivoRechazo").value("Sin cupos suficientes para CRS009"));
    }

    @Test
    void flujoLegadoInscripcionYPago() throws Exception {
        String inscripcion = """
            {"nombre":"Ana","rut":"190110222","email":"ana@duoc.cl","telefono":"912345678",
             "curso":"CRS002 - Diseño"}
            """;
        mvc.perform(post("/inscribir").header("Authorization", ESTUDIANTE)
                        .contentType(MediaType.APPLICATION_JSON).content(inscripcion))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.estado").value("PENDIENTE"));
        mvc.perform(post("/pagar").header("Authorization", ESTUDIANTE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rut\":\"190110222\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pagado").value(true));
        mvc.perform(post("/inscribir").header("Authorization", ESTUDIANTE)
                        .contentType(MediaType.APPLICATION_JSON).content(inscripcion))
                .andExpect(status().isConflict());
        mvc.perform(post("/pagar").header("Authorization", ESTUDIANTE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rut\":\"111111111\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void stats_combinaLosMicroservicios() throws Exception {
        when(servicios.cursos()).thenReturn(List.of(new Remotos.Curso("CRS001", "A", 1, 1, true)));
        when(servicios.totalUsuarios()).thenReturn(6L);
        when(servicios.tasaAprobacion()).thenReturn(null);

        mvc.perform(get("/stats").header("Authorization", ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsuarios").value(6))
                .andExpect(jsonPath("$.cursosStockCritico").value(1))
                .andExpect(jsonPath("$.tasaAprobacion").value("N/D"));

        when(servicios.totalUsuarios()).thenThrow(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de usuarios no está disponible"));
        mvc.perform(get("/stats").header("Authorization", ADMIN))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("El servicio de usuarios no está disponible"));
    }

    @Test
    void rutasInternas_exigenClave() throws Exception {
        mvc.perform(get("/internal/matriculas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/matriculas").header("Authorization", ADMIN)).andExpect(status().isForbidden());
    }
}

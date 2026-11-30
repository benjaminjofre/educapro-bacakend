package com.example.backendeduca.api;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class SeguridadApiTest {

    @Autowired private WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    // ---------- utilidades ----------

    private String token(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String admin() throws Exception { return "Bearer " + token("admin@educapro.cl", "admin123"); }
    private String vendedor() throws Exception { return "Bearer " + token("vendedor@educapro.cl", "vendedor123"); }
    private String estudiante() throws Exception { return "Bearer " + token("estudiante@educapro.cl", "estudiante123"); }

    private static String cursoJson(String codigo, String nombre) {
        return """
            {"codigo":"%s","nombre":"%s","area":"Tecnologia","duracion":"40 horas",
             "cuposSeccion":25,"totalAnual":500,"profesor":"Juan Lopez","precio":260000,"img":""}
            """.formatted(codigo, nombre);
    }

    // ---------- rutas públicas ----------

    @Test
    void catalogoDeCursos_esPublico() throws Exception {
        mvc.perform(get("/api/v1/cursos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").exists())
                .andExpect(jsonPath("$[0].area").exists());
    }

    @Test
    void documentacionOpenApi_esPublica() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    // ---------- autenticación ----------

    @Test
    void login_conClaveIncorrecta_devuelve401() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@educapro.cl\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registro_creaEstudianteYRechazaCorreoDuplicado() throws Exception {
        String email = "nuevo-" + UUID.randomUUID() + "@correo.cl";
        String body = "{\"nombre\":\"Ana\",\"email\":\"" + email + "\",\"password\":\"secreto1\"}";

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"))
                .andExpect(jsonPath("$.token").exists());

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void registro_conDatosInvalidos_devuelve400ConMensaje() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"email\":\"no-es-correo\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    // ---------- CRUD de cursos y roles ----------

    @Test
    void crearCurso_sinToken_devuelve401() throws Exception {
        mvc.perform(post("/api/v1/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cursoJson("TST000", "Sin token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearCurso_comoEstudianteOVendedor_devuelve403() throws Exception {
        mvc.perform(post("/api/v1/cursos").header("Authorization", estudiante())
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST001", "Estudiante")))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/cursos").header("Authorization", vendedor())
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST002", "Vendedor")))
                .andExpect(status().isForbidden());
    }

    @Test
    void crudDeCursos_comoAdmin_cicloCompleto() throws Exception {
        String auth = admin();

        // Crear
        mvc.perform(post("/api/v1/cursos").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST100", "Original")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.area").value("Tecnologia"));

        // Duplicado
        mvc.perform(post("/api/v1/cursos").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST100", "Original")))
                .andExpect(status().isConflict());

        // Actualizar
        mvc.perform(put("/api/v1/cursos/TST100").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST100", "Modificado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Modificado"));

        // Detalle público
        mvc.perform(get("/api/v1/cursos/TST100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Modificado"));

        // Eliminar y comprobar que ya no existe
        mvc.perform(delete("/api/v1/cursos/TST100").header("Authorization", auth))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/cursos/TST100")).andExpect(status().isNotFound());
    }

    @Test
    void crearCurso_conDatosInvalidos_devuelve400() throws Exception {
        mvc.perform(post("/api/v1/cursos").header("Authorization", admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"TST200\",\"nombre\":\"\",\"area\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------- restricción por rol ----------

    @Test
    void stats_soloAdministrador() throws Exception {
        mvc.perform(get("/api/v1/stats")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/stats").header("Authorization", "Bearer token.manipulado.x"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/stats").header("Authorization", vendedor()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/stats").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMatriculas").exists());
    }

    @Test
    void boletas_soloAdminYVendedor() throws Exception {
        mvc.perform(get("/api/v1/boletas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/boletas").header("Authorization", estudiante()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/boletas").header("Authorization", vendedor()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/boletas").header("Authorization", admin()))
                .andExpect(status().isOk());
    }

    // ---------- flujo de negocio completo ----------

    @Test
    void flujoInscripcionYPago_conReglasDeNegocio() throws Exception {
        String est = estudiante();
        String rut = "11.111.111-1";
        String inscripcion = """
            {"nombre":"Juan Perez","rut":"%s","email":"juan@correo.cl",
             "telefono":"+56912345678","curso":"CRS002"}
            """.formatted(rut);

        // Inscribir -> boleta PENDIENTE
        mvc.perform(post("/api/v1/inscribir").header("Authorization", est)
                        .contentType(MediaType.APPLICATION_JSON).content(inscripcion))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.estado").value("PENDIENTE"));

        // Pagar -> PAGADA
        mvc.perform(post("/api/v1/pagar").header("Authorization", est)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rut\":\"" + rut + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.estado").value("PAGADA"));

        // Mismo RUT y mismo curso otra vez -> 409
        mvc.perform(post("/api/v1/inscribir").header("Authorization", est)
                        .contentType(MediaType.APPLICATION_JSON).content(inscripcion))
                .andExpect(status().isConflict());

        // El vendedor ve la orden
        mvc.perform(get("/api/v1/boletas").header("Authorization", vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists());
    }

    @Test
    void pagar_sinInscripcionPendiente_devuelve404() throws Exception {
        mvc.perform(post("/api/v1/pagar").header("Authorization", estudiante())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rut\":\"99.999.999-9\"}"))
                .andExpect(status().isNotFound());
    }
}
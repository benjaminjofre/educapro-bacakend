package com.example.usuarios.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.usuarios.cliente.ServiciosCliente;
import com.example.usuarios.support.Tokens;
import com.example.usuarios.validation.RutValidator;
import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class UsuariosApiTest {
    private static final AtomicInteger SECUENCIA = new AtomicInteger(21_000_000);

    @Autowired private WebApplicationContext context;
    @MockitoBean private ServiciosCliente servicios;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private String login(String email, String password) throws Exception {
        return mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private String bearer(String email, String password) throws Exception {
        return "Bearer " + JsonPath.read(login(email, password), "$.token");
    }

    private String admin() throws Exception { return bearer("admin@educapro.cl", "admin123"); }
    private String vendedor() throws Exception { return bearer("vendedor@educapro.cl", "vendedor123"); }
    private String estudiante() throws Exception { return bearer("estudiante@educapro.cl", "estudiante123"); }
    private String coordinador() throws Exception { return bearer("coordinador@educapro.cl", "coord123"); }

    private static String nuevoRun() {
        String cuerpo = String.valueOf(SECUENCIA.incrementAndGet());
        return cuerpo + RutValidator.calcularDv(cuerpo);
    }

    private static String registroJson(String run, String email, String password) {
        return """
            {"run":"%s","nombre":"Ana","apellidos":"Pérez Soto","email":"%s","password":"%s",
             "fechaNacimiento":"2000-05-10","region":"Región Metropolitana","comuna":"Santiago",
             "direccion":"Av. Siempre Viva 123"}
            """.formatted(run, email, password);
    }

    private static String usuarioJson(String run, String email, String password, String rol) {
        return """
            {"run":"%s","nombre":"Pedro","apellidos":"Soto","email":"%s","password":%s,"rol":"%s",
             "region":"Valparaíso","comuna":"Viña del Mar","direccion":"Calle 1"}
            """.formatted(run, email, password == null ? "null" : "\"" + password + "\"", rol);
    }

    @Test
    void healthYDocumentacion_sonPublicos() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void login_conClaveIncorrecta_devuelve401() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@educapro.cl\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registro_creaEstudianteYRechazaCorreoDuplicado() throws Exception {
        String email = "nuevo-" + UUID.randomUUID().toString().substring(0, 8) + "@gmail.com";

        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), email, "secreto1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"))
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.refreshToken").exists());

        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), email, "secreto1")))
                .andExpect(status().isConflict());
    }

    @Test
    void registro_reglasDelEnunciado_dominioRunYLargoDeClave() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"email\":\"no-es-correo\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), "ana@hotmail.com", "secreto1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("@duoc.cl")));
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("123456789", "ana1@duoc.cl", "secreto1")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), "ana2@profesor.duoc.cl", "clave-demasiado-larga")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), "ana3-" + UUID.randomUUID().toString().substring(0, 6)
                                + "@profesor.duoc.cl", "abcd")))
                .andExpect(status().isCreated());
    }

    @Test
    void refresh_entregaNuevoTokenYMeRestauraLaSesion() throws Exception {
        String body = login("admin@educapro.cl", "admin123");
        String refresh = JsonPath.read(body, "$.refreshToken");
        String acceso = JsonPath.read(body, "$.token");

        mvc.perform(get("/usuarios").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());

        String renovado = mvc.perform(post("/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/usuarios").header("Authorization", "Bearer " + JsonPath.read(renovado, "$.token")))
                .andExpect(status().isOk());

        mvc.perform(post("/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + acceso + "\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + acceso))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@educapro.cl"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    void usuarios_soloAdmin() throws Exception {
        mvc.perform(get("/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/usuarios").header("Authorization", "Bearer token.manipulado.x"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/usuarios").header("Authorization", vendedor())).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios").header("Authorization", estudiante())).andExpect(status().isForbidden());
        mvc.perform(get("/usuarios").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void crudDeUsuarios_comoAdmin_cicloCompleto() throws Exception {
        String auth = admin();
        String email = "pedro-" + UUID.randomUUID().toString().substring(0, 6) + "@duoc.cl";
        when(servicios.tieneCompras(anyLong())).thenReturn(false);
        when(servicios.tieneRegistrosAcademicos(anyLong())).thenReturn(false);

        String creado = mvc.perform(post("/usuarios").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(usuarioJson(nuevoRun(), email, "clave1", "VENDEDOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creado, "$.id");
        String run = JsonPath.read(creado, "$.run");

        mvc.perform(put("/usuarios/" + id).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(usuarioJson(run, email, null, "PROFESOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("PROFESOR"));
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"clave1\"}"))
                .andExpect(status().isOk());

        when(servicios.tieneCursosAsignados((long) id)).thenReturn(true);
        mvc.perform(delete("/usuarios/" + id).header("Authorization", auth)).andExpect(status().isConflict());

        when(servicios.tieneCursosAsignados((long) id)).thenReturn(false);
        mvc.perform(delete("/usuarios/" + id).header("Authorization", auth)).andExpect(status().isNoContent());
        mvc.perform(get("/usuarios/" + id).header("Authorization", auth)).andExpect(status().isNotFound());
    }

    @Test
    void profesores_soloCoordinadorYAdmin() throws Exception {
        mvc.perform(get("/profesores").header("Authorization", coordinador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("profesor@educapro.cl")));
        mvc.perform(get("/profesores").header("Authorization", estudiante())).andExpect(status().isForbidden());
    }

    @Test
    void rutasInternas_exigenLaClaveEntreServicios() throws Exception {
        mvc.perform(get("/internal/usuarios/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/usuarios/1").header("X-Internal-Key", "clave-falsa"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/usuarios/1").header("Authorization", admin()))
                .andExpect(status().isForbidden());

        mvc.perform(get("/internal/usuarios/por-email").param("email", "profesor@educapro.cl")
                        .header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("PROFESOR"))
                .andExpect(jsonPath("$.nombreCompleto").value("Juan López"));
        mvc.perform(get("/internal/usuarios").param("ids", "1,2,999")
                        .header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/internal/usuarios/total").header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber());
        mvc.perform(get("/internal/usuarios/999").header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(status().isNotFound());
    }
}

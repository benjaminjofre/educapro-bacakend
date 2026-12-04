package com.example.backendeduca.api;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import com.example.backendeduca.validation.RutValidator;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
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

    private static final AtomicInteger SECUENCIA = new AtomicInteger(21_000_000);

    /** Genera un RUN válido y único para cada llamada. */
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

    private String admin() throws Exception { return "Bearer " + token("admin@educapro.cl", "admin123"); }
    private String vendedor() throws Exception { return "Bearer " + token("vendedor@educapro.cl", "vendedor123"); }
    private String profesor() throws Exception { return "Bearer " + token("profesor@educapro.cl", "profesor123"); }
    private String coordinador() throws Exception { return "Bearer " + token("coordinador@educapro.cl", "coord123"); }
    private String director() throws Exception { return "Bearer " + token("director@educapro.cl", "director123"); }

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
        String email = "nuevo-" + UUID.randomUUID().toString().substring(0, 8) + "@gmail.com";

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), email, "secreto1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"))
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.refreshToken").exists());

        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), email, "secreto1")))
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

    @Test
    void registro_reglasDelEnunciado_dominioRunYLargoDeClave() throws Exception {
        // Dominio no permitido
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), "ana@hotmail.com", "secreto1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("@duoc.cl")));
        // RUN con dígito verificador incorrecto
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("123456789", "ana1@duoc.cl", "secreto1")))
                .andExpect(status().isBadRequest());
        // Clave de más de 10 caracteres
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), "ana2@profesor.duoc.cl", "clave-demasiado-larga")))
                .andExpect(status().isBadRequest());
        // Todo correcto con @profesor.duoc.cl
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), "ana3-" + UUID.randomUUID().toString().substring(0, 6)
                                + "@profesor.duoc.cl", "abcd")))
                .andExpect(status().isCreated());
    }

    @Test
    void refresh_entregaNuevoTokenYMeRestauraLaSesion() throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@educapro.cl\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String refresh = JsonPath.read(body, "$.refreshToken");
        String acceso = JsonPath.read(body, "$.token");

        // El refresh token NO sirve como token de acceso
        mvc.perform(get("/api/v1/stats").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());

        // Renovar
        String renovado = mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        String nuevoAcceso = JsonPath.read(renovado, "$.token");
        mvc.perform(get("/api/v1/stats").header("Authorization", "Bearer " + nuevoAcceso))
                .andExpect(status().isOk());

        // Un token de acceso NO sirve para renovar
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + acceso + "\"}"))
                .andExpect(status().isUnauthorized());

        // /me (restaurar sesión al recargar) requiere token y no expone la contraseña
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + acceso))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@educapro.cl"))
                .andExpect(jsonPath("$.password").doesNotExist());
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

    // ---------- mantenedor de usuarios ----------

    @Test
    void usuarios_soloAdmin() throws Exception {
        mvc.perform(get("/api/v1/usuarios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", vendedor()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", estudiante()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").exists())
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void crudDeUsuarios_comoAdmin_cicloCompleto() throws Exception {
        String auth = admin();
        String email = "pedro-" + UUID.randomUUID().toString().substring(0, 6) + "@duoc.cl";

        String creado = mvc.perform(post("/api/v1/usuarios").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(usuarioJson(nuevoRun(), email, "clave1", "VENDEDOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(creado, "$.id");
        String run = JsonPath.read(creado, "$.run");

        // El nuevo vendedor puede iniciar sesión
        token(email, "clave1");

        // Editar sin cambiar la clave
        mvc.perform(put("/api/v1/usuarios/" + id).header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(usuarioJson(run, email, null, "ESTUDIANTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"));
        token(email, "clave1");

        mvc.perform(get("/api/v1/usuarios/" + id).header("Authorization", auth))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/v1/usuarios/" + id).header("Authorization", auth))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/usuarios/" + id).header("Authorization", auth))
                .andExpect(status().isNotFound());
    }

    // ---------- categorías, ofertas y stock ----------

    @Test
    void categoriasYOfertas_sonPublicas_stockCriticoSoloPanel() throws Exception {
        mvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").exists());
        mvc.perform(get("/api/v1/cursos").param("categoria", "Marketing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].area").value("Marketing"));
        mvc.perform(get("/api/v1/cursos/ofertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].enOferta").value(true));

        mvc.perform(get("/api/v1/cursos/stock-critico")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/cursos/stock-critico").header("Authorization", estudiante()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/cursos/stock-critico").header("Authorization", vendedor()))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/categorias").header("Authorization", vendedor())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Idiomas\"}"))
                .andExpect(status().isForbidden());
    }

    // ---------- checkout con carrito ----------

    private static String compraJson(String itemsJson) {
        return """
            {"nombre":"Juan","apellidos":"Pérez","email":"juan@gmail.com","telefono":"+56912345678",
             "direccion":"Av. Siempre Viva 123","region":"Región Metropolitana","comuna":"Santiago",
             "items":%s}
            """.formatted(itemsJson);
    }

    @Test
    void checkout_carritoPagoYHistorial() throws Exception {
        String est = estudiante();

        String orden = mvc.perform(post("/api/v1/boletas").header("Authorization", est)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson("[{\"codigo\":\"CRS001\",\"cantidad\":1},{\"codigo\":\"CRS004\",\"cantidad\":2}]")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.data.detalles.length()").value(2))
                .andExpect(jsonPath("$.data.total").value(250000 + 2 * 280000))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(orden, "$.data.id");

        // El vendedor no puede pagar
        mvc.perform(post("/api/v1/boletas/" + id + "/pagar").header("Authorization", vendedor()))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/boletas/" + id + "/pagar").header("Authorization", est))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Pago completado con éxito"))
                .andExpect(jsonPath("$.data.estado").value("PAGADA"));

        // No se puede pagar dos veces
        mvc.perform(post("/api/v1/boletas/" + id + "/pagar").header("Authorization", est))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());

        mvc.perform(get("/api/v1/boletas/mias").header("Authorization", est))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void checkout_carritoVacioOCursoInexistente() throws Exception {
        String est = estudiante();
        mvc.perform(post("/api/v1/boletas").header("Authorization", est)
                        .contentType(MediaType.APPLICATION_JSON).content(compraJson("[]")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/boletas").header("Authorization", est)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson("[{\"codigo\":\"NOEXISTE\",\"cantidad\":1}]")))
                .andExpect(status().isNotFound());
    }

    @Test
    void checkout_sinCuposAlPagar_quedaRechazada() throws Exception {
        String auth = admin();
        // Curso con un solo cupo
        mvc.perform(post("/api/v1/cursos").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cursoJson("TST300", "Un cupo").replace("\"totalAnual\":500", "\"totalAnual\":1")))
                .andExpect(status().isCreated());

        String est = estudiante();
        String item = compraJson("[{\"codigo\":\"TST300\",\"cantidad\":1}]");
        Integer primera = JsonPath.read(mvc.perform(post("/api/v1/boletas").header("Authorization", est)
                .contentType(MediaType.APPLICATION_JSON).content(item))
                .andReturn().getResponse().getContentAsString(), "$.data.id");
        Integer segunda = JsonPath.read(mvc.perform(post("/api/v1/boletas").header("Authorization", est)
                .contentType(MediaType.APPLICATION_JSON).content(item))
                .andReturn().getResponse().getContentAsString(), "$.data.id");

        mvc.perform(post("/api/v1/boletas/" + primera + "/pagar").header("Authorization", est))
                .andExpect(jsonPath("$.data.estado").value("PAGADA"));
        mvc.perform(post("/api/v1/boletas/" + segunda + "/pagar").header("Authorization", est))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("No se pudo realizar el pago"))
                .andExpect(jsonPath("$.data.estado").value("RECHAZADA"))
                .andExpect(jsonPath("$.data.motivoRechazo").exists());
    }

    @Test
    void health_esPublico() throws Exception {
        mvc.perform(get("/api/v1/health")).andExpect(status().isOk());
    }

    // ---------- gestión académica (contexto: profesor, coordinador, director, privacidad) ----------

    /** Registra un estudiante nuevo, le compra y paga el curso indicado y devuelve {token, id}. */
    private String[] estudianteMatriculadoEn(String codigo) throws Exception {
        String email = "alumno-" + UUID.randomUUID().toString().substring(0, 8) + "@gmail.com";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson(nuevoRun(), email, "clave1")))
                .andExpect(status().isCreated());
        String auth = "Bearer " + token(email, "clave1");
        Integer boleta = JsonPath.read(mvc.perform(post("/api/v1/boletas").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson("[{\"codigo\":\"" + codigo + "\",\"cantidad\":1}]")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.data.id");
        mvc.perform(post("/api/v1/boletas/" + boleta + "/pagar").header("Authorization", auth))
                .andExpect(jsonPath("$.data.estado").value("PAGADA"));
        Integer id = JsonPath.read(mvc.perform(get("/api/v1/auth/me").header("Authorization", auth))
                .andReturn().getResponse().getContentAsString(), "$.id");
        return new String[] {auth, String.valueOf(id)};
    }

    @Test
    void flujoAcademico_profesorRegistraYEstudianteVeSoloLoSuyo() throws Exception {
        String prof = profesor();
        String[] alumno = estudianteMatriculadoEn("CRS001");     // CRS001 está asignado al profesor demo
        String[] otro = estudianteMatriculadoEn("CRS001");

        // El profesor ve sus cursos y los alumnos matriculados
        mvc.perform(get("/api/v1/profesor/cursos").header("Authorization", prof))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == 'CRS001')]").exists());
        mvc.perform(get("/api/v1/cursos/CRS001/estudiantes").header("Authorization", prof))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + alumno[1] + ")]").exists());

        // Registra notas y asistencia
        mvc.perform(post("/api/v1/calificaciones").header("Authorization", prof)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"estudianteId\":" + alumno[1]
                                + ",\"evaluacion\":\"Prueba 1\",\"nota\":6.5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nota").value(6.5));
        mvc.perform(post("/api/v1/calificaciones").header("Authorization", prof)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"estudianteId\":" + otro[1]
                                + ",\"evaluacion\":\"Prueba 1\",\"nota\":3.2}"))
                .andExpect(status().isCreated());
        // Nota fuera de escala
        mvc.perform(post("/api/v1/calificaciones").header("Authorization", prof)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"estudianteId\":" + alumno[1]
                                + ",\"evaluacion\":\"Prueba 2\",\"nota\":8}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/asistencias").header("Authorization", prof)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"fecha\":\"2026-01-10\",\"registros\":["
                                + "{\"estudianteId\":" + alumno[1] + ",\"presente\":true},"
                                + "{\"estudianteId\":" + otro[1] + ",\"presente\":false}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // El profesor NO puede calificar en un curso que no tiene asignado
        String[] alumnoCrs003 = estudianteMatriculadoEn("CRS003");
        mvc.perform(post("/api/v1/calificaciones").header("Authorization", prof)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS003\",\"estudianteId\":" + alumnoCrs003[1]
                                + ",\"evaluacion\":\"Prueba 1\",\"nota\":5}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/cursos/CRS003/estudiantes").header("Authorization", prof))
                .andExpect(status().isForbidden());

        // Privacidad: el estudiante solo ve SU información
        mvc.perform(get("/api/v1/estudiante/calificaciones").header("Authorization", alumno[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nota").value(6.5));
        mvc.perform(get("/api/v1/estudiante/cursos").header("Authorization", alumno[0]))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].cursoCodigo").value("CRS001"))
                .andExpect(jsonPath("$[0].aprobado").value(true))
                .andExpect(jsonPath("$[0].porcentajeAsistencia").value(100.0));
        mvc.perform(get("/api/v1/estudiante/asistencias").header("Authorization", otro[0]))
                .andExpect(jsonPath("$[0].presente").value(false));
        // ...y no puede ver los datos del curso completo ni registrar notas
        mvc.perform(get("/api/v1/cursos/CRS001/calificaciones").header("Authorization", alumno[0]))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/calificaciones").header("Authorization", alumno[0])
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"estudianteId\":" + alumno[1]
                                + ",\"evaluacion\":\"Trampa\",\"nota\":7}"))
                .andExpect(status().isForbidden());

        // Director: reporte consolidado, pero no puede registrar notas
        mvc.perform(get("/api/v1/reportes/academico").header("Authorization", director()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCursos").exists())
                .andExpect(jsonPath("$.cursos[?(@.codigo == 'CRS001')].inscritos").exists());
        mvc.perform(post("/api/v1/asistencias").header("Authorization", director())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"fecha\":\"2026-01-10\",\"registros\":["
                                + "{\"estudianteId\":" + alumno[1] + ",\"presente\":false}]}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/reportes/academico").header("Authorization", alumno[0]))
                .andExpect(status().isForbidden());

        // El dashboard del admin ya no muestra un 92% fijo
        mvc.perform(get("/api/v1/stats").header("Authorization", admin()))
                .andExpect(jsonPath("$.tasaAprobacion").value(org.hamcrest.Matchers.endsWith("%")));
    }

    @Test
    void coordinador_asignaProfesor_yVendedorNoPuede() throws Exception {
        String coord = coordinador();
        String profes = mvc.perform(get("/api/v1/profesores").header("Authorization", coord))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Integer profesorId = JsonPath.read(profes, "$[0].id");

        mvc.perform(put("/api/v1/cursos/CRS005/profesor").header("Authorization", coord)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"profesorId\":" + profesorId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profesorId").value(profesorId));

        // El coordinador no edita el catálogo ni la tienda
        mvc.perform(delete("/api/v1/cursos/CRS005").header("Authorization", coord))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/cursos/CRS005/profesor").header("Authorization", vendedor())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"profesorId\":" + profesorId + "}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/profesores").header("Authorization", estudiante()))
                .andExpect(status().isForbidden());

        // Al editar el curso desde el admin no se pierde la asignación
        mvc.perform(get("/api/v1/cursos/CRS005"))
                .andExpect(jsonPath("$.profesorId").value(profesorId));
    }
}

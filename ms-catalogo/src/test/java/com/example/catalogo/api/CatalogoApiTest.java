package com.example.catalogo.api;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.catalogo.cliente.ServiciosCliente;
import com.example.catalogo.dto.UsuarioRemoto;
import com.example.catalogo.support.Tokens;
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
class CatalogoApiTest {
    private static final String ADMIN = Tokens.bearer(1, "admin@educapro.cl", "ADMIN");
    private static final String VENDEDOR = Tokens.bearer(2, "vendedor@educapro.cl", "VENDEDOR");
    private static final String ESTUDIANTE = Tokens.bearer(3, "estudiante@educapro.cl", "ESTUDIANTE");
    private static final String PROFESOR = Tokens.bearer(4, "profesor@educapro.cl", "PROFESOR");
    private static final String COORDINADOR = Tokens.bearer(5, "coordinador@educapro.cl", "COORDINADOR");

    @Autowired private WebApplicationContext context;
    @MockitoBean private ServiciosCliente servicios;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static String cursoJson(String codigo, String nombre) {
        return """
            {"codigo":"%s","nombre":"%s","area":"Tecnología","duracion":"40 horas",
             "cuposSeccion":25,"totalAnual":500,"profesor":"Juan Lopez","precio":260000,"img":""}
            """.formatted(codigo, nombre);
    }

    @Test
    void catalogoCategoriasYOfertas_sonPublicos() throws Exception {
        mvc.perform(get("/cursos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").exists())
                .andExpect(jsonPath("$[0].area").exists())
                .andExpect(jsonPath("$[0].disponible").isNumber())
                .andExpect(jsonPath("$[0].profesorEmail").doesNotExist());
        mvc.perform(get("/cursos").param("categoria", "Marketing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/cursos/ofertas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", hasItem("CRS003")));
        mvc.perform(get("/categorias")).andExpect(status().isOk());
        mvc.perform(get("/health")).andExpect(status().isOk());
    }

    // Los cuatro cursos adicionales de los datos iniciales: dos con oferta y dos a precio normal,
    // y la categoría Idiomas creada para el curso de inglés.
    @Test
    void cursosAdicionales_seCarganConYSinOferta() throws Exception {
        mvc.perform(get("/cursos/CRS010"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.area").value("Idiomas"))
                .andExpect(jsonPath("$.precio").value(240000))
                .andExpect(jsonPath("$.precioOferta").value(195000))
                .andExpect(jsonPath("$.enOferta").value(true));
        mvc.perform(get("/cursos/CRS012"))
                .andExpect(jsonPath("$.precioOferta").value(255000))
                .andExpect(jsonPath("$.enOferta").value(true));
        mvc.perform(get("/cursos/CRS011"))
                .andExpect(jsonPath("$.enOferta").value(false))
                .andExpect(jsonPath("$.precioVigente").value(230000));
        mvc.perform(get("/cursos/CRS013"))
                .andExpect(jsonPath("$.enOferta").value(false))
                .andExpect(jsonPath("$.precioVigente").value(170000));

        mvc.perform(get("/cursos/ofertas"))
                .andExpect(jsonPath("$[*].codigo", hasItem("CRS010")))
                .andExpect(jsonPath("$[*].codigo", hasItem("CRS012")))
                .andExpect(jsonPath("$[*].codigo", not(hasItem("CRS011"))))
                .andExpect(jsonPath("$[*].codigo", not(hasItem("CRS013"))));
        mvc.perform(get("/categorias"))
                .andExpect(jsonPath("$[*].nombre", hasItem("Idiomas")));
    }

    @Test
    void escrituraDeCursos_soloAdmin() throws Exception {
        mvc.perform(post("/cursos").contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST001", "X")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/cursos").header("Authorization", ESTUDIANTE)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST001", "X")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/cursos").header("Authorization", VENDEDOR)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST001", "X")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/categorias").header("Authorization", VENDEDOR)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"Otra\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void crudDeCursos_comoAdmin_cicloCompleto() throws Exception {
        when(servicios.tieneVentas("TST100")).thenReturn(false);
        mvc.perform(post("/cursos").header("Authorization", ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST100", "Curso de prueba")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("TST100"));
        mvc.perform(post("/cursos").header("Authorization", ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST100", "Repetido")))
                .andExpect(status().isConflict());
        mvc.perform(put("/cursos/TST100").header("Authorization", ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(cursoJson("TST100", "Renombrado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Renombrado"));
        mvc.perform(post("/cursos").header("Authorization", ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":\"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(delete("/cursos/TST100").header("Authorization", ADMIN)).andExpect(status().isNoContent());
        mvc.perform(get("/cursos/TST100")).andExpect(status().isNotFound());
    }

    @Test
    void stock_soloPanelAdminYVendedor() throws Exception {
        mvc.perform(get("/cursos/stock-critico")).andExpect(status().isUnauthorized());
        mvc.perform(get("/cursos/stock-critico").header("Authorization", ESTUDIANTE))
                .andExpect(status().isForbidden());
        mvc.perform(get("/cursos/stock").header("Authorization", VENDEDOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].disponible").isNumber());
    }

    @Test
    void asignarProfesor_soloCoordinadorYAdmin_yProfesorVeSusCursos() throws Exception {
        when(servicios.usuario(4L)).thenReturn(
                new UsuarioRemoto(4L, "profesor@educapro.cl", "PROFESOR", "Juan López"));

        mvc.perform(put("/cursos/CRS005/profesor").header("Authorization", VENDEDOR)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"profesorId\":4}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/cursos/CRS005/profesor").header("Authorization", COORDINADOR)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"profesorId\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profesorId").value(4))
                .andExpect(jsonPath("$.profesor").value("Juan López"));
        mvc.perform(delete("/cursos/CRS005").header("Authorization", COORDINADOR))
                .andExpect(status().isForbidden());

        mvc.perform(get("/profesor/cursos").header("Authorization", PROFESOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", hasItem("CRS001")))
                .andExpect(jsonPath("$[*].codigo", hasItem("CRS005")));
        mvc.perform(get("/profesor/cursos").header("Authorization", ESTUDIANTE)).andExpect(status().isForbidden());
    }

    @Test
    void rutasInternas_descuentanStockYExigenClave() throws Exception {
        mvc.perform(post("/internal/stock/descontar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"codigo\":\"CRS004\",\"cantidad\":1}]}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/cursos/CRS004").header("Authorization", ADMIN))
                .andExpect(status().isForbidden());

        int antes = com.jayway.jsonpath.JsonPath.read(mvc.perform(get("/internal/cursos/CRS004")
                        .header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profesorEmail").doesNotExist())
                .andReturn().getResponse().getContentAsString(), "$.disponible");

        mvc.perform(post("/internal/stock/descontar").header("X-Internal-Key", Tokens.CLAVE_INTERNA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"codigo\":\"CRS004\",\"cantidad\":2}]}"))
                .andExpect(status().isOk());
        mvc.perform(get("/internal/cursos/CRS004").header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(jsonPath("$.disponible").value(antes - 2));

        mvc.perform(post("/internal/stock/descontar").header("X-Internal-Key", Tokens.CLAVE_INTERNA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"codigo\":\"CRS004\",\"cantidad\":100000}]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Sin cupos suficientes para CRS004"));
        mvc.perform(get("/internal/cursos").header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").isNumber());
    }
}

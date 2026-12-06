package com.example.academico.api;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.example.academico.cliente.ServiciosCliente;
import com.example.academico.dto.Remotos;
import com.example.academico.support.Tokens;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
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
class AcademicoApiTest {
    private static final String ADMIN = Tokens.bearer(1, "admin@educapro.cl", "ADMIN");
    private static final String VENDEDOR = Tokens.bearer(2, "vendedor@educapro.cl", "VENDEDOR");
    private static final String ALUMNO = Tokens.bearer(3, "estudiante@educapro.cl", "ESTUDIANTE");
    private static final String PROFESOR = Tokens.bearer(4, "profesor@educapro.cl", "PROFESOR");
    private static final String DIRECTOR = Tokens.bearer(6, "director@educapro.cl", "DIRECTOR");
    private static final String OTRO_ALUMNO = Tokens.bearer(7, "otro@duoc.cl", "ESTUDIANTE");

    private static final Remotos.Curso CRS001 = new Remotos.Curso("CRS001", "Programación", "Tecnología",
            "Juan López", 4L, "profesor@educapro.cl");
    private static final Remotos.Curso CRS003 = new Remotos.Curso("CRS003", "Marketing", "Marketing",
            "Carlos Soto", null, null);

    @Autowired private WebApplicationContext context;
    @MockitoBean private ServiciosCliente servicios;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        Map<String, Remotos.Curso> cursos = Map.of("CRS001", CRS001, "CRS003", CRS003);
        Map<Long, Remotos.Usuario> usuarios = Map.of(
                3L, new Remotos.Usuario(3L, "20000003K", "estudiante@educapro.cl", "ESTUDIANTE", "Estudiante Demo"),
                7L, new Remotos.Usuario(7L, "200000080", "otro@duoc.cl", "ESTUDIANTE", "Otro Alumno"));
        when(servicios.curso(anyString())).thenAnswer(i -> {
            Remotos.Curso c = cursos.get(i.<String>getArgument(0));
            if (c == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado");
            return c;
        });
        when(servicios.cursos()).thenReturn(List.of(CRS001, CRS003));
        when(servicios.usuario(any())).thenAnswer(i -> usuarios.get(i.<Long>getArgument(0)));
        when(servicios.usuarios(anyCollection())).thenAnswer(i -> i.<Collection<Long>>getArgument(0).stream()
                .distinct().filter(usuarios::containsKey)
                .collect(Collectors.toMap(Function.identity(), usuarios::get)));
        when(servicios.estudiantesDelCurso("CRS001")).thenReturn(List.of(3L, 7L));
        when(servicios.estudiantesDelCurso("CRS003")).thenReturn(List.of());
        when(servicios.estaMatriculado("CRS001", 3L)).thenReturn(true);
        when(servicios.estaMatriculado("CRS001", 7L)).thenReturn(true);
        when(servicios.cursosDelEstudiante(3L)).thenReturn(List.of("CRS001"));
        when(servicios.cursosDelEstudiante(7L)).thenReturn(List.of("CRS001"));
        when(servicios.matriculas()).thenReturn(Map.of("CRS001", List.of(3L, 7L)));
    }

    private static String nota(String curso, long estudiante, double valor) {
        return "{\"cursoCodigo\":\"%s\",\"estudianteId\":%d,\"evaluacion\":\"Prueba 1\",\"nota\":%s}"
                .formatted(curso, estudiante, valor);
    }

    @Test
    void flujoAcademico_profesorRegistraYEstudianteVeSoloLoSuyo() throws Exception {
        mvc.perform(get("/cursos/CRS001/estudiantes").header("Authorization", PROFESOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", hasItem("Estudiante Demo")));

        mvc.perform(post("/calificaciones").header("Authorization", PROFESOR)
                        .contentType(MediaType.APPLICATION_JSON).content(nota("CRS001", 3, 6.5)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.registradaPor").value("Usuario 4"));
        mvc.perform(post("/calificaciones").header("Authorization", PROFESOR)
                        .contentType(MediaType.APPLICATION_JSON).content(nota("CRS001", 3, 7.5)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/calificaciones").header("Authorization", PROFESOR)
                        .contentType(MediaType.APPLICATION_JSON).content(nota("CRS003", 3, 5.0)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/asistencias").header("Authorization", PROFESOR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"fecha\":\"" + LocalDate.now()
                                + "\",\"registros\":[{\"estudianteId\":3,\"presente\":true},"
                                + "{\"estudianteId\":7,\"presente\":false}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/cursos/CRS003/estudiantes").header("Authorization", PROFESOR))
                .andExpect(status().isForbidden());

        mvc.perform(get("/estudiante/calificaciones").header("Authorization", ALUMNO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nota").value(6.5))
                .andExpect(jsonPath("$[0].cursoNombre").value("Programación"));
        mvc.perform(get("/estudiante/cursos").header("Authorization", ALUMNO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].aprobado").value(true))
                .andExpect(jsonPath("$[0].porcentajeAsistencia").value(100.0));
        mvc.perform(get("/estudiante/asistencias").header("Authorization", OTRO_ALUMNO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].presente").value(false));
        mvc.perform(get("/cursos/CRS001/calificaciones").header("Authorization", ALUMNO))
                .andExpect(status().isForbidden());
        mvc.perform(post("/calificaciones").header("Authorization", ALUMNO)
                        .contentType(MediaType.APPLICATION_JSON).content(nota("CRS001", 3, 7.0)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/reportes/academico").header("Authorization", DIRECTOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMatriculas").value(2))
                .andExpect(jsonPath("$.cursosSinProfesor").value(1));
        mvc.perform(post("/asistencias").header("Authorization", DIRECTOR)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cursoCodigo\":\"CRS001\",\"fecha\":\"" + LocalDate.now()
                                + "\",\"registros\":[{\"estudianteId\":3,\"presente\":true}]}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/reportes/academico").header("Authorization", ALUMNO)).andExpect(status().isForbidden());
        mvc.perform(get("/reportes/academico").header("Authorization", VENDEDOR)).andExpect(status().isForbidden());

        mvc.perform(get("/internal/tasa-aprobacion").header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasa").value(100.0));
        mvc.perform(get("/internal/usuarios/3/tiene-registros").header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(jsonPath("$.resultado").value(true));
        mvc.perform(get("/internal/usuarios/99/tiene-registros").header("X-Internal-Key", Tokens.CLAVE_INTERNA))
                .andExpect(jsonPath("$.resultado").value(false));
    }

    @Test
    void sinToken_401_yRutasInternasExigenClave() throws Exception {
        mvc.perform(get("/estudiante/cursos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/tasa-aprobacion")).andExpect(status().isUnauthorized());
        mvc.perform(get("/internal/tasa-aprobacion").header("Authorization", ADMIN)).andExpect(status().isForbidden());
        mvc.perform(get("/health")).andExpect(status().isOk());
    }

    @Test
    void siVentasNoResponde_seInformaElServicioCaido() throws Exception {
        when(servicios.estudiantesDelCurso("CRS001")).thenThrow(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de ventas no está disponible"));
        mvc.perform(get("/cursos/CRS001/estudiantes").header("Authorization", ADMIN))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("El servicio de ventas no está disponible"));
    }
}

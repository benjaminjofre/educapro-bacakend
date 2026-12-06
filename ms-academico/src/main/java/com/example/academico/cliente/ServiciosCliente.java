package com.example.academico.cliente;

import com.example.academico.dto.Remotos;
import com.example.academico.dto.Resultado;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class ServiciosCliente {
    private final ClienteInterno usuarios;
    private final ClienteInterno catalogo;
    private final ClienteInterno ventas;

    public ServiciosCliente(@Value("${app.servicios.usuarios}") String usuariosUrl,
                            @Value("${app.servicios.catalogo}") String catalogoUrl,
                            @Value("${app.servicios.ventas}") String ventasUrl,
                            @Value("${app.internal-key}") String clave) {
        this.usuarios = new ClienteInterno("usuarios", usuariosUrl, clave);
        this.catalogo = new ClienteInterno("catálogo", catalogoUrl, clave);
        this.ventas = new ClienteInterno("ventas", ventasUrl, clave);
    }

    public Remotos.Curso curso(String codigo) {
        return catalogo.get("/internal/cursos/{codigo}", Remotos.Curso.class, codigo);
    }

    public List<Remotos.Curso> cursos() {
        return catalogo.get("/internal/cursos", new ParameterizedTypeReference<List<Remotos.Curso>>() {});
    }

    public Remotos.Usuario usuario(Long id) {
        return usuarios.get("/internal/usuarios/{id}", Remotos.Usuario.class, id);
    }

    public Map<Long, Remotos.Usuario> usuarios(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        String lista = ids.stream().distinct().map(String::valueOf).collect(Collectors.joining(","));
        List<Remotos.Usuario> encontrados = usuarios.get("/internal/usuarios?ids={ids}",
                new ParameterizedTypeReference<List<Remotos.Usuario>>() {}, lista);
        return encontrados.stream().collect(Collectors.toMap(Remotos.Usuario::id, Function.identity()));
    }

    public Map<String, List<Long>> matriculas() {
        return ventas.get("/internal/matriculas", new ParameterizedTypeReference<Map<String, List<Long>>>() {});
    }

    public List<Long> estudiantesDelCurso(String codigo) {
        return ventas.get("/internal/matriculas/curso/{codigo}", new ParameterizedTypeReference<List<Long>>() {},
                codigo);
    }

    public List<String> cursosDelEstudiante(Long estudianteId) {
        return ventas.get("/internal/matriculas/estudiante/{id}", new ParameterizedTypeReference<List<String>>() {},
                estudianteId);
    }

    public boolean estaMatriculado(String codigo, Long estudianteId) {
        return ventas.get("/internal/matriculas/existe?curso={codigo}&estudiante={id}", Resultado.class,
                codigo, estudianteId).resultado();
    }
}

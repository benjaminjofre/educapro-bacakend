package com.example.ventas.cliente;

import com.example.ventas.dto.Remotos;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

@Component
public class ServiciosCliente {
    private final ClienteInterno usuarios;
    private final ClienteInterno catalogo;
    private final ClienteInterno academico;

    public ServiciosCliente(@Value("${app.servicios.usuarios}") String usuariosUrl,
                            @Value("${app.servicios.catalogo}") String catalogoUrl,
                            @Value("${app.servicios.academico}") String academicoUrl,
                            @Value("${app.internal-key}") String clave) {
        this.usuarios = new ClienteInterno("usuarios", usuariosUrl, clave);
        this.catalogo = new ClienteInterno("catálogo", catalogoUrl, clave);
        this.academico = new ClienteInterno("gestión académica", academicoUrl, clave);
    }

    public Remotos.Curso curso(String codigo) {
        return catalogo.get("/internal/cursos/{codigo}", Remotos.Curso.class, codigo);
    }

    public List<Remotos.Curso> cursos() {
        return catalogo.get("/internal/cursos", new ParameterizedTypeReference<List<Remotos.Curso>>() {});
    }

    public void descontarStock(Remotos.DescuentoStock pedido) {
        catalogo.post("/internal/stock/descontar", pedido, Void.class);
    }

    public Remotos.Usuario usuario(Long id) {
        return usuarios.get("/internal/usuarios/{id}", Remotos.Usuario.class, id);
    }

    public long totalUsuarios() {
        return usuarios.get("/internal/usuarios/total", Remotos.Total.class).total();
    }

    public Double tasaAprobacion() {
        return academico.get("/internal/tasa-aprobacion", Remotos.Tasa.class).tasa();
    }
}

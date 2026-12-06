package com.example.usuarios.cliente;

import com.example.usuarios.dto.Resultado;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ServiciosCliente {
    private final ClienteInterno ventas;
    private final ClienteInterno catalogo;
    private final ClienteInterno academico;

    public ServiciosCliente(@Value("${app.servicios.ventas}") String ventasUrl,
                            @Value("${app.servicios.catalogo}") String catalogoUrl,
                            @Value("${app.servicios.academico}") String academicoUrl,
                            @Value("${app.internal-key}") String clave) {
        this.ventas = new ClienteInterno("ventas", ventasUrl, clave);
        this.catalogo = new ClienteInterno("catálogo", catalogoUrl, clave);
        this.academico = new ClienteInterno("gestión académica", academicoUrl, clave);
    }

    public boolean tieneCompras(Long usuarioId) {
        return ventas.get("/internal/usuarios/{id}/tiene-compras", Resultado.class, usuarioId).resultado();
    }

    public boolean tieneCursosAsignados(Long profesorId) {
        return catalogo.get("/internal/profesores/{id}/tiene-cursos", Resultado.class, profesorId).resultado();
    }

    public boolean tieneRegistrosAcademicos(Long usuarioId) {
        return academico.get("/internal/usuarios/{id}/tiene-registros", Resultado.class, usuarioId).resultado();
    }
}

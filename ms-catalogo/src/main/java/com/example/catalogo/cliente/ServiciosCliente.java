package com.example.catalogo.cliente;

import com.example.catalogo.dto.Resultado;
import com.example.catalogo.dto.UsuarioRemoto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ServiciosCliente {
    private final ClienteInterno usuarios;
    private final ClienteInterno ventas;

    public ServiciosCliente(@Value("${app.servicios.usuarios}") String usuariosUrl,
                            @Value("${app.servicios.ventas}") String ventasUrl,
                            @Value("${app.internal-key}") String clave) {
        this.usuarios = new ClienteInterno("usuarios", usuariosUrl, clave);
        this.ventas = new ClienteInterno("ventas", ventasUrl, clave);
    }

    public UsuarioRemoto usuario(Long id) {
        return usuarios.get("/internal/usuarios/{id}", UsuarioRemoto.class, id);
    }

    public UsuarioRemoto usuarioPorEmail(String email) {
        return usuarios.get("/internal/usuarios/por-email?email={email}", UsuarioRemoto.class, email);
    }

    public boolean tieneVentas(String codigo) {
        return ventas.get("/internal/cursos/{codigo}/tiene-ventas", Resultado.class, codigo).resultado();
    }
}

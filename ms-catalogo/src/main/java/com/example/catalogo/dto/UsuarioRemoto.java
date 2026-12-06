package com.example.catalogo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsuarioRemoto(Long id, String email, String rol, String nombreCompleto) {}

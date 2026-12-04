package com.example.backendeduca.model;

/**
 * Roles del sistema.
 * ADMIN       = Administrador: acceso total (finanzas, mantenedores).
 * VENDEDOR    = Administrativo / Vendedor: gestiona matrículas (ve productos y órdenes).
 * ESTUDIANTE  = Cliente / Estudiante: compra cursos y ve solo su propia información académica.
 * PROFESOR    = Registra calificaciones y asistencia de SUS cursos asignados.
 * COORDINADOR = Coordinador académico: asigna profesores a cursos y hace seguimiento académico.
 * DIRECTOR    = Director académico: consulta reportes académicos.
 */
public enum Rol { ADMIN, VENDEDOR, ESTUDIANTE, PROFESOR, COORDINADOR, DIRECTOR }

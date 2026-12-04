# EducaPro – Backend (DSY1104 Desarrollo Fullstack II)

Backend de la tienda online de cursos **EducaPro**. Está hecho con Spring Boot 4, Java 21, MySQL, Spring Security y JWT.

| Módulo | Puerto | Descripción |
|---|---|---|
| `backendeduca` | 8081 | API REST, lógica de negocio y base de datos |
| `gateway` | 8080 | Spring Cloud Gateway: `/api/**` y Swagger van al backend, el resto al frontend (Vite, 5173) |

## Ejecución

Requisitos: Java 21, Maven y MySQL 8 (la base `educapro` se crea sola).

```bash
cd backendeduca
DB_PASSWORD=tu_clave_mysql mvn spring-boot:run
```

```bash
cd gateway
mvn spring-boot:run
```

- Swagger UI: http://localhost:8080/swagger-ui.html (o directo en el puerto 8081)
- Tests y cobertura: `mvn test`. El reporte de JaCoCo queda en `backendeduca/target/site/jacoco/index.html`.

### Variables de entorno

| Variable | Por defecto | Uso |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/educapro?...` | URL JDBC |
| `DB_USER` | `root` | Usuario MySQL |
| `DB_PASSWORD` | *(vacío)* | Contraseña MySQL. **No se guarda en el repositorio** |
| `JWT_SECRET` | clave de desarrollo | Clave HMAC de los JWT (mínimo 32 caracteres) |
| `JWT_EXPIRATION_MS` | `28800000` (8 h) | Duración del token de acceso |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7 días) | Duración del refresh token |

### Variables del gateway

| Variable | Por defecto | Uso |
|---|---|---|
| `GATEWAY_PORT` | `8080` | Puerto del gateway |
| `BACKEND_URL` | `http://localhost:8081` | A dónde se envían `/api/**` y Swagger |
| `FRONTEND_URL` | `http://localhost:5173` | A dónde se envía el resto de rutas (React) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173,http://localhost:8080` | Orígenes que pueden llamar a `/api/**` con fetch/axios (CORS centralizado en el gateway) |

El frontend debe apuntar sus llamadas a `http://localhost:8080/api/v1/...` (el gateway), no directo al 8081.

### Migración de una base de datos existente

Es automática. Al arrancar, `MigracionEsquema` convierte las columnas `boleta.estado` y `usuario.rol` de `ENUM` a `VARCHAR(20)`, para que acepten el estado `RECHAZADA` y los roles nuevos. Las demás columnas y tablas nuevas las crea `ddl-auto=update`. Se probó contra MySQL 8.4 partiendo de una base creada por la versión anterior.

## Usuarios de prueba

| Rol | Correo | Clave |
|---|---|---|
| ADMIN | admin@educapro.cl | admin123 |
| VENDEDOR | vendedor@educapro.cl | vendedor123 |
| ESTUDIANTE (cliente) | estudiante@educapro.cl | estudiante123 |
| PROFESOR (asignado a CRS001 y CRS002) | profesor@educapro.cl | profesor123 |
| COORDINADOR | coordinador@educapro.cl | coord123 |
| DIRECTOR | director@educapro.cl | director123 |

> Las cuentas que se crean desde la API (registro o mantenedor) deben cumplir las reglas del enunciado: correo `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`, y clave de 4 a 10 caracteres. Las cuentas de prueba existen desde antes y por eso no las cumplen.

## Roles

Unen los roles de la tienda (Anexo 1) con los actores del contexto del instituto:

| Rol | Actor | Puede |
|---|---|---|
| **ADMIN** | Administrador | Todo: mantenedores, finanzas (`/stats`), reportes |
| **VENDEDOR** | Administrativo | Ver productos, stock y órdenes (matrículas). No compra ni modifica |
| **ESTUDIANTE** | Estudiante / Cliente | Comprar cursos y ver **solo su propia** información académica |
| **PROFESOR** | Profesor | Registrar notas y asistencia **solo en sus cursos asignados** |
| **COORDINADOR** | Coordinador académico | Asignar profesores a cursos y ver el seguimiento y los reportes académicos |
| **DIRECTOR** | Director académico | Ver los reportes académicos (solo lectura) |

## Modelo de datos

`USUARIO 1─N BOLETA 1─N DETALLE_BOLETA N─1 PRODUCTO N─1 CATEGORIA`, tal como la propuesta del Anexo 1 (Figura 1, Evaluación 3). En el código, la entidad `Curso` corresponde a la tabla `producto`.

Módulo académico:
- `PRODUCTO N─1 USUARIO` (profesor asignado).
- `CALIFICACION` y `ASISTENCIA`, cada una con estudiante, curso y quién la registró.

Un estudiante está **matriculado** en un curso cuando tiene una boleta `PAGADA` que lo incluye. Las notas usan la escala chilena de 1.0 a 7.0, y se aprueba con un promedio de 4.0 o más.

## Endpoints (`/api/v1`)

### Autenticación (públicos salvo `/me`)
| Método | Ruta | Descripción |
|---|---|---|
| POST | `/auth/register` | Registro de cliente (run, nombre, apellidos, email, password, fechaNacimiento, region, comuna, direccion) |
| POST | `/auth/login` | Devuelve `token` (acceso) y `refreshToken` |
| POST | `/auth/refresh` | `{ "refreshToken": "..." }` y devuelve un par nuevo de tokens |
| GET | `/auth/me` | Usuario de la sesión, para restaurarla al recargar la página |

### Catálogo
| Método | Ruta | Rol |
|---|---|---|
| GET | `/cursos?categoria=` · `/cursos/{codigo}` · `/cursos/ofertas` | Público |
| GET | `/cursos/stock` · `/cursos/stock-critico` | ADMIN, VENDEDOR |
| POST / PUT / DELETE | `/cursos` · `/cursos/{codigo}` | ADMIN |
| GET | `/categorias` | Público |
| POST / PUT / DELETE | `/categorias` · `/categorias/{id}` | ADMIN |

### Usuarios (mantenedor)
| Método | Ruta | Rol |
|---|---|---|
| GET / POST | `/usuarios` | ADMIN |
| GET / PUT / DELETE | `/usuarios/{id}` | ADMIN |

### Compras
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/boletas` | ESTUDIANTE, ADMIN | Checkout: datos de envío + `items: [{codigo, cantidad}]`. Crea una boleta `PENDIENTE` |
| POST | `/boletas/{id}/pagar` | Dueño, ADMIN | Deja la boleta en `PAGADA` (compra exitosa) o `RECHAZADA` con `motivoRechazo` (pago fallido) |
| GET | `/boletas/mias` | Autenticado | Historial propio |
| GET | `/boletas` · `/boletas/{id}` | ADMIN, VENDEDOR | Órdenes y su detalle |
| POST | `/inscribir` · `/pagar` | ESTUDIANTE, ADMIN | Flujo anterior de un solo curso (se mantiene por compatibilidad) |
| GET | `/stats` | ADMIN | Indicadores del dashboard |

### Gestión académica
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/profesores` | COORDINADOR, ADMIN | Lista de profesores |
| PUT | `/cursos/{codigo}/profesor` | COORDINADOR, ADMIN | `{ "profesorId": 4 }`: asigna el profesor al curso |
| GET | `/profesor/cursos` | PROFESOR | Mis cursos asignados |
| GET | `/cursos/{codigo}/estudiantes` | PROFESOR asignado, COORDINADOR, DIRECTOR, ADMIN | Matriculados con su promedio y % de asistencia |
| GET | `/cursos/{codigo}/calificaciones` · `/cursos/{codigo}/asistencias` | Igual que la anterior | Registros del curso |
| POST | `/calificaciones` | PROFESOR asignado, ADMIN | `{cursoCodigo, estudianteId, evaluacion, nota, fecha?}` |
| PUT / DELETE | `/calificaciones/{id}` | PROFESOR asignado, ADMIN | Corregir o eliminar una nota |
| POST | `/asistencias` | PROFESOR asignado, ADMIN | Pasar lista: `{cursoCodigo, fecha, registros: [{estudianteId, presente}]}`. Si ya existe un registro del día, se actualiza |
| GET | `/estudiante/cursos` | ESTUDIANTE | Mis cursos con promedio, aprobado y % de asistencia |
| GET | `/estudiante/calificaciones` · `/estudiante/asistencias` | ESTUDIANTE | Solo mis registros |
| GET | `/reportes/academico` | DIRECTOR, COORDINADOR, ADMIN | Reporte consolidado por curso: inscritos, promedio, % de aprobación y % de asistencia |

Todos los errores responden con el mismo formato: `{ "status": 400, "message": "..." }`.

## Rendimiento

Las respuestas JSON se envían comprimidas con gzip, lo que ayuda con conexiones lentas o móviles.

## Reglas de validación (Anexo 1)

- **Usuario**: el RUN es requerido, tiene 7 a 9 caracteres sin puntos ni guion y se valida el dígito verificador. Nombre de máximo 50 caracteres, apellidos de máximo 100, correo de máximo 100 con dominio permitido. Dirección requerida, de máximo 300. Fecha de nacimiento opcional.
- **Producto**: código de mínimo 3 caracteres, nombre de máximo 100, descripción de máximo 500. Precio ≥ 0, stock ≥ 0 y stock crítico opcional ≥ 0. La categoría es requerida. El precio de oferta debe ser menor que el precio normal.

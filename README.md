# EducaPro – Backend con microservicios (DSY1104 Desarrollo Fullstack II)

Backend de la tienda online de cursos **EducaPro**. Está hecho con Spring Boot 4, Java 21, MySQL, Spring Security, JWT y Spring Cloud Gateway.

## Arquitectura

```
                         Frontend React (5173)
                                  │
                                  ▼
                 ┌────────────────────────────────┐
                 │  gateway (8080)                │
                 │  /api/v1/...  →  traduce ruta  │
                 └──┬──────────┬──────────┬───────┬┘
                    ▼          ▼          ▼       ▼
             ms-usuarios  ms-catalogo  ms-ventas  ms-academico
               (8082)       (8083)      (8084)      (8085)
                  │            │           │           │
          educapro_usuarios  _catalogo  _ventas   _academico   (una base de datos por servicio)
```

| Proyecto | Puerto | Responsabilidad | Base de datos |
|---|---|---|---|
| `gateway` | 8080 | Punto de entrada único: traduce las rutas, aplica CORS y unifica Swagger y el estado de los servicios | — |
| `ms-usuarios` | 8082 | Registro, login, JWT (acceso + refresh), mantenedor de usuarios y lista de profesores | `educapro_usuarios` |
| `ms-catalogo` | 8083 | Cursos (productos), categorías, ofertas, stock y asignación de profesores | `educapro_catalogo` |
| `ms-ventas` | 8084 | Checkout, boletas, pagos, historial e indicadores del dashboard (`/stats`) | `educapro_ventas` |
| `ms-academico` | 8085 | Calificaciones, asistencia, seguimiento del estudiante y reportes | `educapro_academico` |

Cada microservicio es un proyecto Spring Boot independiente, con su propia base de datos. Ninguno lee las tablas de otro. Cuando un servicio necesita datos de otro, los pide por REST.

## Traducción de rutas en el gateway

El frontend llama siempre a rutas públicas `http://localhost:8080/api/v1/...`. El gateway elige el microservicio según la ruta y la **traduce** a la ruta interna del servicio, quitando el prefijo `/api/v1` con `RewritePath`:

```java
.route("ms-catalogo", r -> r.path("/api/v1/cursos/**", "/api/v1/categorias/**", "/api/v1/profesor/**")
        .filters(f -> f.rewritePath("/api/v1/(?<ruta>.*)", "/${ruta}"))
        .uri(catalogo))
```

| Ruta pública (gateway) | Microservicio | Ruta interna |
|---|---|---|
| `/api/v1/auth/**`, `/api/v1/usuarios/**`, `/api/v1/profesores` | ms-usuarios | `/auth/**`, `/usuarios/**`, `/profesores` |
| `/api/v1/cursos/**`, `/api/v1/categorias/**`, `/api/v1/profesor/**` | ms-catalogo | `/cursos/**`, `/categorias/**`, `/profesor/**` |
| `/api/v1/boletas/**`, `/api/v1/inscribir`, `/api/v1/pagar`, `/api/v1/stats` | ms-ventas | `/boletas/**`, `/inscribir`, `/pagar`, `/stats` |
| `/api/v1/cursos/{codigo}/estudiantes`, `/calificaciones`, `/asistencias` | ms-academico | `/cursos/{codigo}/estudiantes`, … |
| `/api/v1/calificaciones/**`, `/api/v1/asistencias/**`, `/api/v1/estudiante/**`, `/api/v1/reportes/**` | ms-academico | `/calificaciones/**`, `/asistencias/**`, `/estudiante/**`, `/reportes/**` |
| `/api/v1/docs/{servicio}` | el servicio indicado | `/v3/api-docs` (con `SetPath`) |
| `/api/v1/health` | el propio gateway | consulta `/health` de los 4 servicios |
| cualquier otra ruta que no sea `/api/**` | frontend (5173) | igual |

- Las rutas de ms-academico bajo `/api/v1/cursos/{codigo}/...` tienen prioridad (`order(1)`) sobre el catálogo.
- Cada respuesta trae el encabezado `X-Servicio`, que indica qué microservicio la atendió.
- Si un microservicio está apagado, el gateway responde `503` con `{ "status": 503, "message": "El microservicio ms-... no está disponible" }`.
- Las rutas `/internal/**` (comunicación entre servicios) **no** se publican en el gateway.

## Comunicación entre microservicios

| Quién llama | A quién | Para qué |
|---|---|---|
| ms-ventas | ms-catalogo | Precio vigente y cupos al comprar; descontar stock al pagar |
| ms-ventas | ms-usuarios | RUN del comprador; total de usuarios para `/stats` |
| ms-ventas | ms-academico | Tasa de aprobación para `/stats` |
| ms-catalogo | ms-usuarios | Validar que el usuario asignado como profesor tenga rol PROFESOR |
| ms-catalogo | ms-ventas | No eliminar cursos con ventas |
| ms-usuarios | ms-ventas, ms-catalogo, ms-academico | No eliminar usuarios con compras, cursos asignados o notas |
| ms-academico | ms-catalogo, ms-ventas, ms-usuarios | Datos del curso, alumnos matriculados y nombres |

- Las llamadas usan `RestClient` contra rutas `/internal/**`, protegidas con el encabezado `X-Internal-Key` (variable `INTERNAL_KEY`, la misma en todos).
- Los 4 servicios validan el **mismo JWT** (misma `JWT_SECRET`). Solo ms-usuarios lo emite.
- El token incluye el id (`uid`), el rol y el nombre del usuario.
- Si un servicio no responde, el que llama devuelve `503` con un mensaje claro y no guarda cambios a medias.

## Ejecución

Requisitos: Java 21, Maven y MySQL 8. Las 4 bases de datos se crean solas.

Abre una terminal por proyecto, en este orden:

```bash
cd ms-usuarios
DB_PASSWORD=tu_clave_mysql mvn spring-boot:run
```

```bash
cd ms-catalogo
DB_PASSWORD=tu_clave_mysql mvn spring-boot:run
```

```bash
cd ms-ventas
DB_PASSWORD=tu_clave_mysql mvn spring-boot:run
```

```bash
cd ms-academico
DB_PASSWORD=tu_clave_mysql mvn spring-boot:run
```

```bash
cd gateway
mvn spring-boot:run
```

También puedes ejecutar cada `*Application.java` desde IntelliJ. Levanta ms-usuarios primero: así ms-catalogo puede resolver el id del profesor de prueba al cargar sus datos (si no, lo reintenta en el siguiente arranque).

- Estado de todo el sistema: http://localhost:8080/api/v1/health
- Swagger unificado (los 4 servicios, con selector arriba a la derecha): http://localhost:8080/swagger-ui.html
- Tests de todos los proyectos: `mvn test` desde la raíz. El reporte de JaCoCo de cada servicio queda en `ms-*/target/site/jacoco/index.html`.

### Variables de entorno de los microservicios

| Variable | Por defecto | Uso |
|---|---|---|
| `SERVER_PORT` | 8082 / 8083 / 8084 / 8085 | Puerto del servicio |
| `DB_URL` | `jdbc:mysql://localhost:3306/educapro_<servicio>?createDatabaseIfNotExist=true&...` | URL JDBC |
| `DB_USER` | `root` | Usuario MySQL |
| `DB_PASSWORD` | *(vacío)* | Contraseña MySQL. **No se guarda en el repositorio** |
| `JWT_SECRET` | clave de desarrollo | Clave HMAC del JWT. **Debe ser la misma en los 4** (mínimo 32 caracteres) |
| `INTERNAL_KEY` | clave de desarrollo | Clave de las llamadas internas. **Debe ser la misma en los 4** |
| `JWT_EXPIRATION_MS` | `28800000` (8 h) | Solo ms-usuarios: duración del token de acceso |
| `JWT_REFRESH_EXPIRATION_MS` | `604800000` (7 días) | Solo ms-usuarios: duración del refresh token |
| `USUARIOS_URL`, `CATALOGO_URL`, `VENTAS_URL`, `ACADEMICO_URL` | `http://localhost:808x` | Dónde encontrar a los otros servicios |

### Variables del gateway

| Variable | Por defecto | Uso |
|---|---|---|
| `GATEWAY_PORT` | `8080` | Puerto del gateway |
| `USUARIOS_URL` | `http://localhost:8082` | ms-usuarios |
| `CATALOGO_URL` | `http://localhost:8083` | ms-catalogo |
| `VENTAS_URL` | `http://localhost:8084` | ms-ventas |
| `ACADEMICO_URL` | `http://localhost:8085` | ms-academico |
| `FRONTEND_URL` | `http://localhost:5173` | A dónde se envía el resto de rutas (React) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173,http://localhost:8080` | Orígenes que pueden llamar a `/api/**` (CORS centralizado en el gateway) |

El frontend no cambia: debe seguir llamando a `http://localhost:8080/api/v1/...` (el gateway).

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

El modelo de la propuesta del Anexo 1 (`USUARIO 1─N BOLETA 1─N DETALLE_BOLETA N─1 PRODUCTO N─1 CATEGORIA`) queda repartido entre los servicios. Las relaciones entre servicios se guardan como **id**, no como llave foránea:

| Servicio | Tablas | Referencias a otros servicios |
|---|---|---|
| ms-usuarios | `usuario` | — |
| ms-catalogo | `producto` (entidad `Curso`), `categoria` | `producto.profesor_id` → usuario |
| ms-ventas | `boleta`, `detalle_boleta` | `boleta.usuario_id` → usuario, `detalle_boleta.producto_codigo` → producto (guarda nombre y precio al momento de la compra) |
| ms-academico | `calificacion`, `asistencia` | `estudiante_id` → usuario, `producto_codigo` → producto |

- Los cupos vendidos los lleva ms-catalogo. ms-ventas los descuenta al pagar con una llamada que bloquea la fila, para evitar sobreventa.
- Un estudiante está **matriculado** en un curso cuando tiene una boleta `PAGADA` que lo incluye.
- Las notas usan la escala chilena de 1.0 a 7.0. Se aprueba con un promedio de 4.0 o más.

> **Si vienes de la versión monolítica** (base `educapro`): los microservicios usan bases nuevas (`educapro_usuarios`, etc.) y cargan sus datos de prueba al arrancar. Los datos de la base antigua no se copian.

## Endpoints (públicos, a través del gateway: `/api/v1`)

### Autenticación · ms-usuarios (públicos salvo `/me`)
| Método | Ruta | Descripción |
|---|---|---|
| POST | `/auth/register` | Registro de cliente (run, nombre, apellidos, email, password, fechaNacimiento, region, comuna, direccion) |
| POST | `/auth/login` | Devuelve `token` (acceso) y `refreshToken` |
| POST | `/auth/refresh` | `{ "refreshToken": "..." }` y devuelve un par nuevo de tokens |
| GET | `/auth/me` | Usuario de la sesión, para restaurarla al recargar la página |

### Usuarios · ms-usuarios
| Método | Ruta | Rol |
|---|---|---|
| GET / POST | `/usuarios` | ADMIN |
| GET / PUT / DELETE | `/usuarios/{id}` | ADMIN |
| GET | `/profesores` | COORDINADOR, ADMIN |

### Catálogo · ms-catalogo
| Método | Ruta | Rol |
|---|---|---|
| GET | `/cursos?categoria=` · `/cursos/{codigo}` · `/cursos/ofertas` | Público |
| GET | `/cursos/stock` · `/cursos/stock-critico` | ADMIN, VENDEDOR |
| POST / PUT / DELETE | `/cursos` · `/cursos/{codigo}` | ADMIN |
| GET | `/categorias` | Público |
| POST / PUT / DELETE | `/categorias` · `/categorias/{id}` | ADMIN |
| PUT | `/cursos/{codigo}/profesor` | COORDINADOR, ADMIN. `{ "profesorId": 4 }` |
| GET | `/profesor/cursos` | PROFESOR: sus cursos asignados |

### Compras · ms-ventas
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/boletas` | ESTUDIANTE, ADMIN | Checkout: datos de envío + `items: [{codigo, cantidad}]`. Crea una boleta `PENDIENTE` |
| POST | `/boletas/{id}/pagar` | Dueño, ADMIN | Deja la boleta en `PAGADA` (compra exitosa) o `RECHAZADA` con `motivoRechazo` (sin cupos) |
| GET | `/boletas/mias` | Autenticado | Historial propio |
| GET | `/boletas` · `/boletas/{id}` | ADMIN, VENDEDOR | Órdenes y su detalle |
| POST | `/inscribir` · `/pagar` | ESTUDIANTE, ADMIN | Flujo anterior de un solo curso (se mantiene por compatibilidad) |
| GET | `/stats` | ADMIN | Indicadores del dashboard |

### Gestión académica · ms-academico
| Método | Ruta | Rol | Descripción |
|---|---|---|---|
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

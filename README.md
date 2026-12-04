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

### Migración si ya tenías la base de datos creada

Hibernate creó la columna `boleta.estado` como `ENUM('PENDIENTE','PAGADA')`. Para que acepte el nuevo estado `RECHAZADA`, ejecuta una sola vez:

```sql
ALTER TABLE boleta  MODIFY estado VARCHAR(20) NOT NULL;
ALTER TABLE usuario MODIFY rol    VARCHAR(20) NOT NULL;
```

El resto de las columnas nuevas (run, apellidos, descripción, oferta, etc.) las agrega `ddl-auto=update` automáticamente.

## Usuarios de prueba

| Rol | Correo | Clave |
|---|---|---|
| ADMIN | admin@educapro.cl | admin123 |
| VENDEDOR | vendedor@educapro.cl | vendedor123 |
| ESTUDIANTE (cliente) | estudiante@educapro.cl | estudiante123 |

> Las cuentas que se crean desde la API (registro o mantenedor) deben cumplir las reglas del enunciado: correo `@duoc.cl`, `@profesor.duoc.cl` o `@gmail.com`, y clave de 4 a 10 caracteres. Las cuentas de prueba existen desde antes y por eso no las cumplen.

## Roles

- **ADMIN**: acceso total.
- **VENDEDOR**: ve productos, stock y órdenes (lista y detalle). No compra ni modifica nada.
- **ESTUDIANTE** (cliente): solo la tienda: comprar, pagar y ver su historial.

## Modelo de datos

`USUARIO 1─N BOLETA 1─N DETALLE_BOLETA N─1 PRODUCTO N─1 CATEGORIA`, tal como la propuesta del Anexo 1 (Figura 1, Evaluación 3). En el código, la entidad `Curso` corresponde a la tabla `producto`.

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

Todos los errores responden con el mismo formato: `{ "status": 400, "message": "..." }`.

## Reglas de validación (Anexo 1)

- **Usuario**: el RUN es requerido, tiene 7 a 9 caracteres sin puntos ni guion y se valida el dígito verificador. Nombre de máximo 50 caracteres, apellidos de máximo 100, correo de máximo 100 con dominio permitido. Dirección requerida, de máximo 300. Fecha de nacimiento opcional.
- **Producto**: código de mínimo 3 caracteres, nombre de máximo 100, descripción de máximo 500. Precio ≥ 0, stock ≥ 0 y stock crítico opcional ≥ 0. La categoría es requerida. El precio de oferta debe ser menor que el precio normal.

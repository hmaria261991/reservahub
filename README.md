# ReservaHub

Plataforma full-stack para reservar espacios de un coworking (escritorios, salas, oficinas y salones) **sin que dos personas puedan reservar el mismo espacio a la misma hora**, aunque lo intenten exactamente en el mismo milisegundo.

**Stack:** Java 21 · Spring Boot 3.4 · Spring Security + JWT · Spring Data JPA · MySQL 8.4 · Flyway · React 19 + TypeScript + Vite · Docker Compose · GitHub Actions · Testcontainers

---

## Arrancarlo en 1 comando

```bash
docker compose up --build
```

| Qué | Dónde |
|---|---|
| Aplicación web | http://localhost:3000 |
| Swagger (documentación interactiva de la API) | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |

Usuarios de demo (se crean solos la primera vez):

| Rol | Email | Contraseña |
|---|---|---|
| Admin | `admin@reservahub.dev` | `Admin123!` |
| Usuaria | `demo@reservahub.dev` | `Demo123!` |

### Desarrollo local (sin Docker para el código)

```bash
docker compose up db                 # solo MySQL
cd backend && mvn spring-boot:run    # API en :8080
cd frontend && npm install && npm run dev   # web en :5173 (Vite reenvía /api al backend)
```

### Tests

```bash
cd backend && mvn verify   # necesita Docker activo para el test de concurrencia
```

---

## Arquitectura

```mermaid
flowchart LR
    B[Navegador] -->|:3000| N[Nginx<br/>React compilado]
    N -->|/api/*| A[Spring Boot API<br/>:8080]
    A -->|JPA / Flyway| D[(MySQL 8.4)]
```

- **Nginx** sirve el frontend y reenvía `/api` al backend → el navegador ve un solo origen, no hace falta CORS en producción.
- **Backend organizado por funcionalidad** (`auth`, `space`, `booking`, `admin`), no por capa técnica. Cada paquete tiene su controller, service, repository y DTOs. Así se lee “qué hace la app” mirando las carpetas.

```
backend/src/main/java/com/reservahub/
├── auth/        registro, login, /me
├── booking/     reservas: la lógica anti-solapamiento vive aquí
├── space/       catálogo de espacios + disponibilidad
├── admin/       estadísticas y gestión (solo ROLE_ADMIN)
├── security/    JWT: emisión, validación y filtro
├── config/      seguridad, OpenAPI, reloj, datos de demo
└── common/      excepciones de dominio y manejador global de errores
```

### Modelo de datos

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : hace
    SPACES ||--o{ BOOKINGS : recibe
    USERS {
        bigint id PK
        varchar email UK
        varchar role
    }
    SPACES {
        bigint id PK
        varchar type
        int capacity
        decimal hourly_price
        boolean active
    }
    BOOKINGS {
        bigint id PK
        bigint user_id FK
        bigint space_id FK
        datetime start_time
        datetime end_time
        varchar status
    }
```

### API

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/auth/register` · `/api/auth/login` | público |
| GET | `/api/me` | autenticado |
| GET | `/api/spaces?type=` · `/api/spaces/{id}` · `/api/spaces/{id}/availability?date=` | público |
| POST | `/api/bookings` | autenticado |
| GET | `/api/bookings/me?page=` | autenticado |
| PATCH | `/api/bookings/{id}/cancel` | dueña de la reserva o admin |
| GET | `/api/admin/stats` · `/api/admin/bookings` | admin |
| POST/PUT/DELETE | `/api/admin/spaces[/{id}]` | admin |

---

## Decisiones técnicas (y por qué)

### 1. Cómo se evita la doble reserva — el corazón del proyecto
El problema clásico: dos peticiones llegan a la vez, ambas preguntan “¿está libre?”, ambas reciben “sí” y ambas insertan. Validar en el frontend o con un `if` en Java no basta.

Solución en `BookingService.create()`:
1. `SELECT ... FOR UPDATE` sobre la fila del **espacio** (`@Lock(PESSIMISTIC_WRITE)`). Las demás transacciones que quieran ese mismo espacio esperan.
2. Con el bloqueo tomado: comprobar solapamiento e insertar.
3. Commit → se libera el bloqueo → la siguiente ve la reserva nueva y recibe **409 Conflict**.

Detalles que vale la pena explicar en una entrevista:
- **Se bloquea por espacio**, no la tabla entera: reservar la Sala A no frena a quien reserva la Sala B.
- **`READ_COMMITTED` explícito.** MySQL usa `REPEATABLE_READ` por defecto, que toma una “foto” de los datos en la primera lectura. Si esa foto se tomara antes de conseguir el bloqueo, no veríamos la reserva recién confirmada por otra transacción.
- **Intervalos semiabiertos** `[inicio, fin)`: 10:00–11:00 y 11:00–12:00 no chocan. La condición es `inicio_a < fin_b AND inicio_b < fin_a`.
- **Lo demuestra un test**: `BookingConcurrencyTest` lanza 8 hilos reservando la misma franja a la vez contra un MySQL real (Testcontainers) y comprueba que gana exactamente uno.

*Alternativas que conozco y por qué no:* bloqueo optimista con `@Version` (aquí no hay una fila que versionar: el conflicto es entre filas que todavía no existen); una restricción `EXCLUDE` (existe en PostgreSQL, no en MySQL); una tabla de franjas fijas con `UNIQUE (space_id, slot)` (funciona, pero obliga a usar duraciones fijas).

### 2. Seguridad stateless con JWT
- Token firmado con HMAC-SHA256; el secreto llega por variable de entorno, nunca en el código.
- Contraseñas con **BCrypt**. El login devuelve el mismo error si el email no existe o si la contraseña es incorrecta, para no revelar qué emails existen.
- El registro público siempre crea `USER`: nadie se da de alta como admin desde la API.
- CSRF desactivado **a propósito**: el token viaja en una cabecera, no en una cookie.
- *Mejora posible:* refresh tokens y cookie `HttpOnly` en lugar de `localStorage` para reducir el riesgo ante XSS.

### 3. El esquema lo controla Flyway, no Hibernate
`ddl-auto: none` y migraciones versionadas en `db/migration`. Cada cambio de esquema queda en Git, se revisa y se aplica igual en todos los entornos. Las restricciones `CHECK`, `UNIQUE` y `FOREIGN KEY` protegen los datos aunque haya un bug en Java.

### 4. Errores consistentes (RFC 7807)
`GlobalExceptionHandler` convierte las excepciones de dominio (`NotFound` → 404, `Conflict` → 409, `BusinessRule` → 422) en `ProblemDetail`. Los servicios no saben nada de HTTP, y el frontend siempre recibe el mismo formato, incluido un mapa `errors` campo → mensaje para mostrarlo junto a cada input.

### 5. Detalles de calidad
- **DTOs como `record`**: nunca se expone una entidad JPA (ni el hash de la contraseña).
- **`@EntityGraph`** en los listados para evitar el problema N+1.
- **`Clock` inyectado**: los tests congelan el tiempo en lugar de depender de la hora real.
- **Borrado lógico** de espacios: se conserva el historial de reservas.
- **`open-in-view: false`**: las consultas ocurren dentro del servicio, no al serializar la respuesta.
- **Dockerfiles multi-etapa**: la imagen final del backend solo lleva el JRE y el `.jar`, se ejecuta con un usuario sin privilegios y tiene healthcheck.
- **CI**: cada push compila, ejecuta los tests (incluido el de concurrencia) y construye las imágenes.

---

## Roadmap: lo que voy a construir yo

Cada punto está pensado para practicar algo que suelen preguntar en entrevistas. **Recomendación: hazlos tú, sin generar el código, y escribe un commit por funcionalidad.**

- [ ] **Tests de controladores** con `@WebMvcTest` + `spring-security-test` (por ejemplo, que un USER reciba 403 en `/api/admin/**`).
- [ ] **Editar una reserva** (cambiar la hora) reutilizando la lógica de solapamiento.
- [ ] **Horario de apertura por espacio** (columnas nuevas → migración `V2__...`).
- [ ] **Email de confirmación** asíncrono con `@Async` o un evento de Spring (`ApplicationEventPublisher`).
- [ ] **Recordatorio** una hora antes con `@Scheduled`.
- [ ] **Caché** del catálogo de espacios con `@Cacheable` (y explicar cuándo se invalida).
- [ ] **Refresh tokens** + cookie `HttpOnly`.
- [ ] **Rate limiting** en `/api/auth/login` (Bucket4j).
- [ ] **Desplegarlo** (Railway, Render o una VM con Docker) y poner el enlace aquí arriba.
- [ ] **Frontend:** React Query para la caché de datos y tests con Vitest + Testing Library.

---

## Cómo lo presentaría en una entrevista (2 minutos)

1. **Problema:** “Reservas de espacios donde la regla más importante es que nunca haya dos reservas solapadas.”
2. **Demo:** reservar desde la web, intentar la misma franja con otra cuenta → 409 y la franja se marca ocupada.
3. **Código:** abrir `BookingService.create()` y explicar el bloqueo + `READ_COMMITTED`.
4. **Prueba:** enseñar `BookingConcurrencyTest` en verde en GitHub Actions.
5. **Siguiente paso:** qué cambiaría para escalar (ver roadmap).

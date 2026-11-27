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



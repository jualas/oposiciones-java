# oposiciones-java

Backend **Spring Boot** de una plataforma de estudio para oposiciones. El contrato HTTP está en `contracts/openapi.json`. La importación de paquetes de contenido (`POST /api/admin/content-packages`) es propia de este backend; FastAPI queda congelado y no la ofrece.

Es un portfolio Java junior: capas clásicas, contrato compartido y una revisión de seguridad antes de darlo por cerrado.

## Diagrama

```mermaid
flowchart LR
  Browser["Navegador"] --> UI["Frontend React / nginx<br/>127.0.0.1:5174"]
  UI -->|"/api"| API["Spring Boot<br/>127.0.0.1:18081"]
  API --> DB[("PostgreSQL 16<br/>127.0.0.1:5435")]
  API --> JWT["JWT HS256"]
```

Capas dentro de la API:

```mermaid
flowchart LR
  C["controller"] --> S["service"]
  S --> R["repository"]
  R --> D["domain / PostgreSQL"]
```

## Decisiones

- **Capas, no hexagonal.** `controller → service → repository`. Es la estructura que se espera en una entrevista Java junior y la que comprueba ArchUnit. El ADR está en [`docs/architecture/0001-arquitectura.md`](docs/architecture/0001-arquitectura.md).
- **Contrato HTTP versionado.** Los tests de contrato comparan las respuestas correctas con `contracts/openapi.json`. Las fechas salen como `LocalDateTime`, igual que las columnas `TIMESTAMP` de la API de referencia. La importación de paquetes es una ruta de este backend.
- **Autorización por recurso.** El rol se comprueba en el servidor. Un formador solo ve y cambia sus grupos; un intento queda ligado al usuario del token; una pregunta pendiente de revisión no se puede responder.
- **Swagger apagado por defecto.** Solo se publica con `OPENAPI_ENABLED=true`, pensado para el entorno local.
- **Sin Lombok.** Records y constructores explícitos.
- **Datos de demostración ficticios.** Correos `@example.com` y contraseñas de prueba.

## Arranque local

Hace falta Docker. Copia el ejemplo de entorno y cambia el secreto:

```bash
cp .env.example .env
# Sustituye JWT_SECRET por una cadena aleatoria de al menos 32 caracteres.
docker compose up -d --build
```

| Qué | Dónde |
|---|---|
| Aplicación | http://127.0.0.1:5174 |
| API | http://127.0.0.1:18081 |
| Health | `GET /api/health` → `{"status":"ok"}` |
| Swagger | http://127.0.0.1:18081/swagger-ui.html con `OPENAPI_ENABLED=true` |

Usuarios de demostración:

| Rol | Correo | Contraseña |
|---|---|---|
| Opositor | `opositor@example.com` | `DemoOpositor2024!` |
| Formador | `formador@example.com` | `DemoFormador2024!` |
| Administrador | `admin@example.com` | `DemoAdmin2024!` |

Para desarrollar solo la API:

```bash
docker compose up -d postgres
./mvnw spring-boot:run
```

En ese caso el proceso local escucha en el puerto 8080. `frontend/` con `npm run dev` reenvía `/api` a `127.0.0.1:18081`.

## Ejemplos curl

```bash
# Salud
curl -sS http://127.0.0.1:18081/api/health

# Login
TOKEN=$(curl -sS -X POST http://127.0.0.1:18081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"opositor@example.com","password":"DemoOpositor2024!"}' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')

# Perfil
curl -sS http://127.0.0.1:18081/api/auth/me \
  -H "Authorization: Bearer $TOKEN"

# Práctica: el enunciado no incluye la respuesta correcta
curl -sS 'http://127.0.0.1:18081/api/questions/practice?limit=1' \
  -H "Authorization: Bearer $TOKEN"

# Un formador lista sus grupos
TRAINER=$(curl -sS -X POST http://127.0.0.1:18081/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"formador@example.com","password":"DemoFormador2024!"}' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')
curl -sS http://127.0.0.1:18081/api/groups \
  -H "Authorization: Bearer $TRAINER"
```

Los errores vuelven como `ProblemDetail` con el campo `detail`. Una validación incorrecta responde 422.

## Swagger

Con `OPENAPI_ENABLED=true` en `.env` y el backend recreado:

![Listado de operaciones en Swagger UI](docs/images/swagger-ui.png)

![Detalle de POST /api/auth/login](docs/images/swagger-login.png)

## Verificación

```bash
bash scripts/check.sh
```

`mvn verify` (Testcontainers, ArchUnit y tests de contrato) y gitleaks. Es el mismo comando que el CI.

La revisión de seguridad de esta entrega está en [`docs/appsec-f7.md`](docs/appsec-f7.md).

## Documentación y arquitectura

- Manual de uso ilustrado (ciclos de vida de Administrador, Formador y Opositor): [`docs/MANUAL_DE_USO.md`](docs/MANUAL_DE_USO.md).
- Decisiones de arquitectura: [`docs/architecture/0001-arquitectura.md`](docs/architecture/0001-arquitectura.md).

## Licencia

© 2026 Juan Antonio Francés Pérez. Todos los derechos reservados.

El código se publica solo para que pueda consultarse. No se concede permiso para copiarlo, modificarlo, distribuirlo ni usarlo en otros proyectos.

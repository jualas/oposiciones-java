---
trigger: glob
description: Arquitectura de oposiciones-java (capas Spring y frontend por funciones).
globs: ["src/**/*.java", "src/**/*.yml", "src/**/*.sql", "contracts/**", "frontend/src/**"]
---
<!-- Generado desde .cursor/rules/architecture-spring.mdc por Skills-Rules/scripts/sync-agent-rules.sh: editar el .mdc -->

# Arquitectura oposiciones-java (resumen del ADR 0001)

Si esta rule y `docs/architecture/0001-arquitectura.md` discrepan, manda el ADR.

## Capas (`es.jualas.oposicionesjava`)

- `controller`: REST. Llama a `service`. Prohibido inyectar `repository` o `EntityManager`.
- `service`: casos de uso, transacción, autorización por recurso.
- `repository`: Spring Data. Lo usan los servicios, no los controllers.
- `domain`: entidades JPA. No importan Spring Web.
- `dto`: records de API, nunca entidades.
- `config`: Security, ProblemDetail, OpenAPI. Único cableado extra además de la clase `@SpringBootApplication`.

## Contrato y datos

- Paths y esquemas salen de `contracts/openapi.json`. El paquete de contenido se valida con `contracts/paquete-contenido.schema.json`.
- Sobre un esquema Alembic ya creado, Flyway usa línea base 2 y no reejecuta la semilla. El catálogo de cuerpos se lee detrás de `CuerpoCatalog`.
- Secretos en `.env`. Datos de demo con `@example.com`, nunca correos reales.

## Frontend

- `frontend/src/features/<función>/`: `ui` → `application` → `data`. `ui` no importa `data`.
- `domain` no importa React, `fetch` ni otras capas.
- Una función solo se importa por su `index.ts`.
- Las rutas salen de `contracts/openapi.json`. Los tipos están en `frontend/src/shared/api/schema.d.ts`.

## Verificación

- `bash scripts/check.sh` (frontend, mvn verify y gitleaks) en verde antes de dar algo por terminado.

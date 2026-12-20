---
trigger: glob
description: Arquitectura Spring Boot de oposiciones-java (capas clásicas).
globs: ["src/**/*.java", "src/**/*.yml", "src/**/*.sql", "contracts/**"]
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

- Paths y esquemas salen de `contracts/openapi.json`. No inventar endpoints.
- Secretos en `.env`. Datos de demo con `@example.com`, nunca correos reales.

## Verificación

- `bash scripts/check.sh` (mvn verify + gitleaks) en verde antes de dar algo por terminado.

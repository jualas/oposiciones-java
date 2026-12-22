# Instrucciones para agentes de IA

Punto de entrada común para agentes de programación (Cursor, Claude Code, Codex…) que trabajen en este repo.

## Producto

Backend Spring Boot de una plataforma de estudio para oposiciones, con un contrato HTTP fijo (`contracts/openapi.json`) que consume el frontend React.

El contenido de estudio entra solo como paquete JSON versionado. Este repositorio no lleva preguntas reales, ni generación con modelos, ni Dify, ni rutas del servidor.

## Stack y comandos

| Para… | Comando |
|---|---|
| Arrancar en local | `docker compose up -d --build` (UI en `127.0.0.1:5174`) |
| Tests | `./mvnw test` (Postgres vía Testcontainers) |
| **Verificación completa** (lo mismo que el CI) | `scripts/check.sh` |

## Arquitectura (obligatoria)

- Decisiones: [`docs/architecture/`](docs/architecture/) (ADR). Si algo discrepa, manda el ADR.
- Resumen: `.cursor/rules/architecture-spring.mdc`.
- El backend lo comprueba `ArchitectureRulesTest` (ArchUnit) y el frontend `frontend/scripts/check-architecture.mjs`, ambos dentro de `scripts/check.sh`: no se desactivan ni se les añaden excepciones sin cambiar antes el ADR.

Backend: `controller → service → repository`. DTO en `dto`. Entidades en `domain`. Cableado en `config` + `@SpringBootApplication`.

Frontend: `frontend/src/features/<función>/` con `ui → application → data`. `domain` sin React ni `fetch`. Una función solo se importa por su `index.ts`.

## Roles de agente y límites

Cada sesión de agente trabaja en **un** rol. Si la tarea pide salir de él, parar y decirlo.

| Rol | Puede | Pregunta antes de | Nunca |
|---|---|---|---|
| **Implementación** | Editar código y tests (`controller`, `service`, `repository`, `dto`, `domain`, `config`, `frontend/src`); ejecutar `scripts/check.sh` | Tocar dependencias del `pom.xml` o de `frontend/package.json`, esquema Flyway, CI o ADR | Desactivar tests; commitear secretos; push a `main`; escribir datos reales de usuarios |
| **Arquitectura / diseño** | Proponer y redactar ADR y `architecture-spring.mdc` | Cambiar la regla de dependencias o la estructura de paquetes | Implementar la feature que está diseñando sin aprobación |
| **Revisión / seguridad** | Leer todo, ejecutar escáneres y tests, escribir informe | — | Modificar código (salvo arreglo explícito) |

## Definición de terminado

- [ ] `scripts/check.sh` en verde (ArchUnit, tests, gitleaks).
- [ ] Tests nuevos o actualizados para el comportamiento cambiado.
- [ ] Si cambió una decisión: ADR y `architecture-spring.mdc` actualizados en el mismo PR.
- [ ] Antes de publicar o desplegar: revisión de seguridad sin hallazgos altos abiertos.
- [ ] Rama propia, commits pequeños, PR con tabla requisito → evidencia.

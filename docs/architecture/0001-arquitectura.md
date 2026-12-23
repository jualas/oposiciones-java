# ADR 0001 — Arquitectura de oposiciones-java

- **Estado:** aceptada (2026-12-13)
- **Nivel:** 2 (API backend; capas clásicas, no hexagonal)

## Contexto

Backend HTTP con autenticación, roles (opositor / formador / administrador), Postgres y el mismo contrato que la API FastAPI existente. Servirá de portfolio Java junior y de segundo backend del frontend React. Varios agentes pueden trabajar por fases (F0–F7). Hace falta una estructura que un entrevistador reconozca y que una máquina pueda comprobar.

Se elige nivel 2 (API) y **no** la variante hexagonal (`api → application → domain ← infrastructure`): el objetivo es la arquitectura por capas clásica de Spring.

## Decisión

### Capas

| Capa | Paquete | Responsabilidad | Puede importar |
|---|---|---|---|
| Controller | `controller` | HTTP: validar DTO, llamar al servicio, devolver JSON | `service`, `dto`, `config` (errores) |
| Service | `service` | Casos de uso, transacción, autorización por recurso (IDOR) | `repository`, `dto`, `domain` |
| Repository | `repository` | Spring Data / SQL | `domain` |
| Domain | `domain` | Entidades JPA (F1) | nada de `controller` ni de Spring Web |
| DTO | `dto` | Records de entrada/salida; nunca entidades | — |
| Config | `config` | Security, OpenAPI, `RestControllerAdvice` (ProblemDetail RFC 9457) | las demás (punto de cableado de Spring) |

**Regla de dependencias:** `controller → service → repository`. Un controller no inyecta un repositorio. Un servicio no conoce HTTP.

El único punto de composición es `OposicionesJavaApplication` más los `@Configuration` de `config/`.

### Estructura de carpetas

```
src/main/java/es/jualas/oposicionesjava/
  OposicionesJavaApplication.java
  config/           # SecurityConfig, ApiExceptionHandler
  controller/
  service/
  repository/
  domain/           # F1
  dto/
src/main/resources/
  application.yml
  db/migration/     # Flyway
contracts/openapi.json   # contrato FastAPI (fuente de verdad de paths y esquemas)
scripts/check.sh
```

### Convenciones

- **Errores:** en el borde, `ProblemDetail` (RFC 9457). Nada de trazas al cliente. Los servicios lanzan excepciones de dominio; el advice las traduce.
- **Configuración:** variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `OPENAPI_ENABLED`). `.env` fuera de git.
- **Seguridad:** CORS cerrado (no `*`). JWT en F2. Swagger apagado salvo `OPENAPI_ENABLED=true`.
- **Nombres:** sin Lombok. Records para DTO.
- **Contrato:** los paths HTTP viven en `contracts/openapi.json`. El paquete de contenido vive en `contracts/paquete-contenido.schema.json`, con un ejemplo ficticio. FastAPI sigue congelado y no incorpora la importación.

### Verificación

- Test de arquitectura: `ArchitectureRulesTest` (ArchUnit).
- `scripts/check.sh`: comprobación del frontend (contrato generado, tipos, regla de dependencias, tests y build) + `mvn verify` (incluye ArchUnit y Testcontainers) + gitleaks. Lo ejecuta el CI.

Se comprobó una vez que el test de capas **falla** si un `controller` importa `repository`.

## Alternativas descartadas

- **Hexagonal / puertos y adaptadores** — más purista para APIs, peor encaje en entrevistas junior y en tutoriales Spring Data.
- **Reutilizar el repo FastAPI** — mezcla lenguajes en un mismo repositorio. Repo nuevo.
- **Lombok** — atajos que en una entrevista hay que saber explicar; aquí no aporta.

## Consecuencias

- Positivas: mapa mental claro; ArchUnit corta atajos; el frontend puede apuntar a este backend en F6.
- Coste: menos aislamiento del dominio respecto a JPA que en hexagonal.
- Cambiar esta decisión exige un ADR nuevo y actualizar `.cursor/rules/architecture-spring.mdc` y `ArchitectureRulesTest` en el mismo PR.

## Revisión (2026-12-20): app de producción

Este backend pasa a ser la aplicación de producción, separada del procesado de contenido, que vive en otro sistema y entrega su resultado como paquetes de contenido versionados. Se revisa la decisión y **se mantienen las capas clásicas**:

- La aplicación es sobre todo gestión de datos (usuarios, grupos, temarios, práctica e intentos) con poca lógica propia; la lógica de contenido no está aquí.
- Hay 55 tests y ArchUnit que comprueba las capas; migrar a hexagonal costaría más de lo que aporta.

Es una **excepción consciente** al principio de que el dominio no dependa de la base de datos: las entidades llevan anotaciones JPA y los servicios usan Spring Data. Para acotarla:

- Lo que hable con algo externo (por ejemplo, la importación de paquetes de contenido) va detrás de una interfaz en `service`, con su implementación aparte.
- Si aparece lógica de negocio no trivial, va en métodos de dominio o servicios sin dependencias de Spring Web, y se prueba con tests unitarios sin base de datos.

## Frontend (2026-12-20)

El frontend React se organiza por funciones, nivel 2 de cliente:

```
frontend/src/
  app/                 # cableado: qué panel muestra cada rol
  features/<función>/
    domain/            # reglas puras, sin React ni fetch
    data/              # llamadas HTTP
    application/       # hooks
    ui/                # pantallas
    index.ts           # lo único que importan app y las demás funciones
  shared/api/          # cliente HTTP y tipos generados desde contracts/openapi.json
```

Funciones: `auth`, `practica`, `convocatoria`, `temario`, `formador`, `administracion`.

**Regla:** `ui → application → data`. `ui` no importa `data`. `domain` no importa React, `fetch` ni las otras capas. Una función solo importa otra por su `index.ts`.

El cliente no inventa rutas: `contractUrl` solo acepta paths de `contracts/openapi.json`, y `schema.d.ts` se regenera en `scripts/check.sh`. La regla la comprueba `frontend/scripts/check-architecture.mjs`. Se verificó una vez que falla si `domain` importa React.

## Importación de paquetes (2026-12-20)

`POST /api/admin/content-packages` solo lo usa un administrador. El cuerpo se valida contra el esquema 1.x (la 1.1.0 añade examen de procedencia, cita, explicación, fuente y aviso de revisión, todos opcionales). `correct_index` fuera de `options` rechaza el paquete. El mismo `package_id` con el mismo contenido no duplica itinerario, temario ni preguntas. Si el contenido cambia, la importación responde conflicto.

La lógica está detrás de `ContentPackageImporter`. El tipo de oposición entra como fila de `exam_tracks`, no como lista fijada en el código. Una pregunta `generated` queda siempre en `pending_review`, aunque el paquete diga otra cosa, y no sale en práctica hasta que se apruebe. El repositorio solo guarda el esquema y el ejemplo ficticio.

El tema de unas preguntas ya cargadas se añade con `POST /api/admin/content-packages/{package_id}/topics`, sin repetir el paquete. Solo rellena las que no tienen tema, para no pisar una corrección hecha al revisar (`PATCH /api/questions/{question_id}/topic`). Si un tema o una pregunta no existen, no cambia nada. La práctica acepta un tema (`syllabus_uid`) junto con la oposición.

## Línea base sobre Alembic (2026-12-20)

La base de estudio estaba en la revisión Alembic 006. Flyway no puede aplicar `V1` encima: las tablas ya existen y la semilla de demostración no debe entrar.

Si el esquema no está vacío y no hay historial de Flyway, la línea base es la versión 2. Así no se ejecutan `V1` ni `V2`. Después corren `V3` y `V4`: tablas del paquete de contenido y valores del enum `questionsource` (`generated`, `official` y el valor heredado `dify_generated`). Una base vacía sigue aplicando `V1` a `V4`, incluida la semilla ficticia.

Las claves de esa base siguen siendo `SERIAL`. Hibernate las trata como identidad al insertar. La línea base se probó primero sobre una copia restaurada y después se aplicó a la base de estudio.

## Catálogo de cuerpos (2026-12-20)

El administrador consulta el catálogo de cuerpos y puede abrir un itinerario en borrador. La lectura del fichero va detrás de `CuerpoCatalog`. El fichero es información pública de acceso, no un banco de preguntas. Solo el administrador ve `/api/admin/cuerpos` y `/api/admin/cuerpos/{cuerpo_id}/preparar`.

# Revisión de seguridad F7

Fecha: 2026-12-19. Alcance: API Spring Boot, frontend copiado, Compose local y las imágenes que ese Compose construye.

## Mapa

- Superficie: puertos publicados solo en `127.0.0.1` (`5174`, `18081`, `5435`). No hay túnel ni publicación en `0.0.0.0`.
- Activos: usuarios de demostración, hashes bcrypt, JWT, temario y preguntas.
- Actores: anónimo, opositor, formador, administrador. No hay LLM ni herramientas de agente en esta aplicación.

## Escáneres

| Comprobación | Resultado |
|---|---|
| `trivy image` backend, HIGH/CRITICAL | 0 |
| `trivy image` frontend, HIGH/CRITICAL | 0 |
| `trivy image` Postgres, HIGH/CRITICAL | 0 |
| `trivy config` de los tres Dockerfile | 0 |
| `npm audit` del frontend, producción y completo | 0 |
| Dependencias Maven | sin HIGH/CRITICAL en el escaneo de la imagen |

## Hallazgos corregidos

### Alta — respuestas de preguntas pendientes

`POST /api/attempts` devolvía `correct_index` de cualquier pregunta, también de las marcadas `pending_review`, que la práctica oculta. Un opositor autenticado podía obtener la respuesta. Ahora esas preguntas responden 404, igual que una pregunta inexistente. Cubierto por `pendingReviewQuestionCannotBeAttempted`.

### Alta — imágenes con parche disponible

Las imágenes fijadas en F6 acumulaban CVE altas y críticas de Alpine, nginx, OpenSSL y, en Postgres, del binario `gosu` compilado con Go 1.24.6. El Compose reconstruye las tres imágenes: `apk upgrade`, nginx 1.30.9 y `su-exec` en lugar de `gosu`. Postgres corre como usuario `postgres`.

### Alta — frontend sin `USER` y dependencias de desarrollo

`frontend/Dockerfile` declara `USER 101`. `npm audit fix` dejó el lockfile sin avisos, incluido Vite.

## Revisión manual

Verificado:

- Login y registro son los únicos POST públicos. El rol del token sale del usuario guardado, no del cliente. El registro público solo crea opositores.
- JWT HS256, secreto de al menos 32 caracteres y fallo al arrancar si falta.
- Grupos, temario y miembros se resuelven contra el formador dueño; un recurso ajeno responde 404.
- `/api/attempts/mine` solo devuelve intentos del usuario del token.
- El temario visible exige pertenecer al grupo.
- CORS desactivado. Errores sin traza. Actuator solo expone `health`.
- Swagger permanece cerrado mientras `OPENAPI_ENABLED` es falso. Con la opción activa, las rutas de documentación se abren a propósito para el entorno local.
- Contenedores de API y frontend: usuario no root, raíz de solo lectura, `no-new-privileges`, sin montajes del host.
- El frontend guarda el JWT en `localStorage` y nginx envía CSP `script-src 'self'`.

## Residual, por debajo de alta

- La caducidad del JWT por defecto es de 7 días, igual que el contrato de la API de referencia. No hay refresh token.
- El registro no tiene el mismo límite de intentos que el login.
- El límite de login cuenta por IP remota. Detrás de nginx, esa IP es la del proxy, así que el cupo es compartido en el Compose local.
- Cualquier formador puede listar el banco completo de preguntas, con `correct_index`. Es el comportamiento del panel de formador, no un filtro por grupo.
- La cabecera `Server: nginx` sigue visible aunque `server_tokens off` está en el `server`.
- HSTS no se envía: el Compose local habla HTTP en localhost.

No quedan hallazgos altos abiertos en este alcance.

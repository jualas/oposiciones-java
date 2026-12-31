# Manual de uso — Plataforma de Oposiciones

Guía ilustrada del ciclo de vida completo de los tres perfiles de la aplicación (**Administrador**, **Formador** y **Opositor**). Todas las capturas están tomadas en un entorno limpio con cuentas ficticias `@example.com`.

## Índice

1. [Acceso y estructura de la interfaz](#1-acceso-y-estructura-de-la-interfaz)
2. [Ciclo de vida del Administrador](#2-ciclo-de-vida-del-administrador)
3. [Ciclo de vida del Formador](#3-ciclo-de-vida-del-formador)
4. [Ciclo de vida del Opositor](#4-ciclo-de-vida-del-opositor)
5. [Resumen del flujo entre roles](#5-resumen-del-flujo-entre-roles)

---

## 1. Acceso y estructura de la interfaz

Al abrir la aplicación se presenta la pantalla de **inicio de sesión y registro** (el alta libre crea cuentas de `opositor`; los roles `formador` y `administrador` se asignan en servidor).

![Pantalla de inicio de sesión y registro](images/manual/01-login.png)

Una vez iniciada la sesión, la aplicación utiliza un **espacio de trabajo a pantalla completa**:

- **Barra superior fija**: botón **`☰`** para ocultar o mostrar el menú lateral (tanto en escritorio como en móvil), usuario conectado, perfil activo, **selector rápido de perfil** (exclusivo de la cuenta `administrador`) y botón **Salir**.
- **Menú lateral izquierdo**: muestra únicamente las secciones propias del perfil activo.
- **Área de trabajo principal**: ocupa el 100 % del ancho disponible con una sola vista activa cada vez (y lectura centrada cómoda al realizar un test).

---

## 2. Ciclo de vida del Administrador

El administrador prepara la oferta de oposiciones, publica itinerarios, habilita formadores, supervisa la cola de preguntas generadas y gestiona sus tokens de API/MCP.

### 2.1. Explorar el catálogo oficial de cuerpos y añadir un cuerpo a preparación

En **Catálogo de cuerpos** se consultan los cuerpos y escalas con filtros por búsqueda, familia administrativa, nivel y grupo. Al seleccionar un cuerpo de la tabla izquierda, el panel derecho muestra sus datos completos (órgano, titulación, acceso y fuente oficial) y permite pulsar **Añadir para preparar**, creando el itinerario en estado *Borrador*.

![Catálogo de cuerpos del administrador](images/manual/02-admin-catalogo.png)

### 2.2. Publicar y gestionar itinerarios

En **Itinerarios** se pueden crear itinerarios manualmente o revisar los añadidos desde el catálogo. Con **Publicar / Pasar a borrador** se controla qué itinerarios quedan visibles para los formadores.

![Gestión y publicación de itinerarios](images/manual/03-admin-itinerarios.png)

### 2.2b. Publicar convocatorias oficiales e hitos del calendario

En **Convocatorias** el administrador da de alta convocatorias vinculadas a un itinerario (código único, año, turno, plazas, fase oficial y enlaces al BOE y la sede electrónica) y gestiona su calendario de hitos marcando los plazos críticos (cierre de instancias, subsanación, fecha de examen…). Una convocatoria que sigue algún opositor no se puede eliminar: con **Despublicar** deja de ofrecerse y quienes ya la siguen conservan sus notas y su progreso.

### 2.3. Activar itinerarios a formadores

En **Formadores** el administrador concede o revoca permisos (*entitlements*) seleccionando el correo del formador y el itinerario publicado que podrá impartir.

![Activaciones de itinerarios a formadores](images/manual/04-admin-activaciones.png)

### 2.4. Revisar la cola de preguntas (`pending_review`)

Todas las preguntas importadas desde paquetes generados o creadas como borrador entran en estado `pending_review` y no aparecen a los opositores hasta ser validadas. Desde **Revisión de preguntas** el administrador puede filtrar por estado, itinerario y procedencia (examen oficial o generada con IA), ver el tema, la respuesta marcada y la cita que la justifica, y **Aprobar para práctica**, **Descartar** o **Devolver a revisión**. Las que llevan un aviso salen primero. Una pregunta descartada nunca llega a práctica y se puede recuperar desde **Descartadas**. Con **Cambiar tema** o **Poner tema** se corrige el tema del temario de una pregunta.

![Bandeja de revisión de preguntas del administrador](images/manual/05-admin-revision.png)

### 2.5. Consultar estadísticas globales

En **Estadísticas** se supervisa de forma agregada la actividad de todos los grupos, sus formadores responsables, los alumnos, la convocatoria declarada, los intentos y el porcentaje de acierto.

![Estadísticas globales por grupo](images/manual/05b-admin-estadisticas.png)

### 2.6. Gestionar tokens personales de API / MCP

En **Tokens API / MCP** el administrador puede emitir tokens personales revocables (`opo_pat_...`) con caducidad configurable (7 a 90 días) para conectar clientes o scripts de automatización. El token completo se muestra una única vez al crearlo y puede revocarse al instante desde la tabla.

![Gestión de tokens personales de API y MCP](images/manual/06-admin-tokens-mcp.png)

### 2.7. Cambiar de perfil activo sin cerrar sesión y ocultar el menú lateral

Desde la barra superior, el administrador dispone del selector **Perfil: `Administrador` | `Formador` | `Opositor`**. Al cambiar a **Formador** (u **Opositor**), la sesión adopta estrictamente los permisos y la interfaz de ese perfil —mostrando el aviso *Vista desde Administrador*— y permite volver a **Administrador** en un clic sin desloguearse.

![Cambio rápido de perfil activo de Administrador a Formador](images/manual/07-admin-cambio-perfil.png)

Pulsando el botón **`☰`** se oculta el menú lateral para aprovechar el 100 % del ancho de pantalla:

![Área de trabajo al 100 % con el menú lateral oculto](images/manual/08-admin-sidebar-oculto.png)

---

## 3. Ciclo de vida del Formador

El formador organiza sus grupos y alumnos, publica el temario con fechas de apertura, redacta o revisa preguntas y hace seguimiento del rendimiento por convocatoria.

### 3.1. Crear grupos y añadir alumnos

En **Grupos y alumnos** se crea un grupo (asociándolo opcionalmente a un itinerario activado) y, al seleccionarlo en la tabla izquierda, se añaden opositores ya registrados mediante su correo electrónico en el panel derecho.

![Gestión de grupos y alumnos del formador](images/manual/09-formador-grupos-alumnos.png)

### 3.2. Organizar temario y programar aperturas en el calendario

En **Temario y calendario** se selecciona el grupo, se crean bloques de temario, se añaden temas con su contenido y se fija la fecha y hora local de apertura. Los opositores del grupo solo ven cada tema a partir de su fecha programada.

![Temario y programación de aperturas por grupo](images/manual/10-formador-temario-calendario.png)

### 3.3. Crear borradores y revisar preguntas

En **Preguntas y revisión** el formador puede dar de alta nuevas preguntas borrador (entran automáticamente en `pending_review`) y revisar o aprobar las preguntas de sus grupos e itinerarios habilitados.

![Banco y revisión de preguntas del formador](images/manual/11-formador-preguntas-revision.png)

### 3.4. Consultar rendimiento, estado administrativo y artículos débiles

En **Resumen de grupos** el formador ve el número de intentos, el porcentaje de acierto, la convocatoria principal declarada y el **estado administrativo** de cada alumno (por ejemplo *Instancia presentada*, *En subsanación* o *Admitido definitivo*), sin acceso nunca a sus notas ni a su checklist personales. También puede filtrar por convocatoria y detectar los artículos con mayor número de fallos en el grupo.

![Resumen de rendimiento de grupos del formador](images/manual/12-formador-resumen.png)

*(El formador dispone además de su propia sección **Tokens API / MCP** equivalente a la del administrador, acotada a su rol.)*

---

## 4. Ciclo de vida del Opositor

La vista del opositor elimina cualquier ruido de gestión para centrarse en el estudio diario.

### 4.1. Practicar tests

En **Practicar test** se elige una oposición (las de los grupos del opositor; no se mezclan bancos), un tema concreto o todos, y el número de preguntas de la tanda (3, 5, 10 o 20). Las preguntas se presentan en un formato centrado y cómodo de lectura; al pulsar **Comprobar respuesta** se resalta la opción correcta y se actualiza el contador de aciertos de la sesión.

![Práctica de tests del opositor](images/manual/13-opositor-practica.png)

### 4.2. Consultar el temario abierto

En **Mi temario** el opositor elige su grupo y consulta únicamente los temas cuya fecha de apertura ya ha llegado.

![Temario visible para el opositor](images/manual/14-opositor-temario.png)

### 4.3. Gestionar mis convocatorias, plazos críticos y checklist

En **Mis convocatorias** el opositor puede seguir varias convocatorias oficiales en paralelo y marcar una como **Principal** (que se sincroniza automáticamente con sus intentos e historial). Para cada convocatoria dispone de:

- **Línea de tiempo oficial** de fases y **cuenta atrás del próximo plazo crítico** con enlaces directos al BOE y la sede electrónica.
- **Estado administrativo personal** (visible para su formador en el resumen de grupos).
- **Justificante / número de registro, checklist interactivo y notas personales**, estrictamente privados.
- Bloque desplegable inferior con el identificador manual clásico y el historial de cambios.

![Declaración e historial de convocatoria del opositor](images/manual/15-opositor-convocatoria.png)

---

## 5. Resumen del flujo entre roles

```mermaid
flowchart LR
  Admin["Administrador"] -->|"1. Prepara cuerpo y publica itinerario"| Track["Itinerario publicado"]
  Admin -->|"2. Activa itinerario"| Formador["Formador"]
  Formador -->|"3. Crea grupo, alumnos y temario"| Grupo["Grupo con calendario"]
  Formador -->|"4. Crea / aprueba preguntas"| Banco["Banco validado"]
  Admin -->|"Revisa cola pending_review"| Banco
  Grupo --> Opositor["Opositor"]
  Banco --> Opositor
  Opositor -->|"5. Practica y declara convocatoria"| Stats["Resumen y artículos débiles"]
  Stats --> Formador
  Stats --> Admin
```

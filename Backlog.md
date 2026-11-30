# Backlog

Tareas del TP ordenadas por prioridad. Cada tarea = una rama + un PR (ver [`AGENTS.md`](AGENTS.md)).
Estado: `[ ]` pendiente · `[~]` en curso · `[x]` hecha.

- **P0** — arranque y setup base.
- **P1** — obligatorio para aprobar (recorrido feliz completo).
- **P2** — calidad, robustez, estándares y entregables de `docs/`.
- **P3** — extras opcionales del enunciado (con P0–P2 terminados).

## Reglas transversales para cualquier tarea pendiente (leer antes de tocar código)

- **Capas de Fowler estrictas** bajo `ar.edu.unsam.ddso.tp`: sin lógica de negocio en `controller` ni `telegram`; invariantes en `model` usando *Static Factory Methods* (`create(...)`) para evitar `CT_CONSTRUCTOR_THROW` de SpotBugs; el `service` orquesta y mapea a DTOs.
- **DTOs:** solo `record` inmutables sin lógica; cualquier `List` en un `record` lleva `List.copyOf(...)` en el constructor compacto. Nunca exponer entidades JPA.
- **Sin dependencias nuevas** en `pom.xml` salvo que la tarea lo autorice explícitamente o el grupo lo apruebe.
- **NullAway (`ar.edu.unsam.ddso.tp`):** anotar con `@Nullable` de `org.jspecify.annotations.Nullable` todo parámetro, campo o retorno que pueda ser `null`.
- **Migraciones Flyway:** nunca editar `V1__create_initial_schema.sql` ni `db/seed/V2__seed_initial_data.sql`; cualquier cambio de esquema va en una nueva `V3__*.sql` compatible con H2 2.x y PostgreSQL 17.
- **Idioma y tests:** código, comentarios, excepciones y tests en **inglés** (`// Given`, `// When`, `// Then`); docs en **español**. Tests unitarios con `@ExtendWith(MockitoExtension.class)` (sin `@SpringBootTest`, salvo tests de repositorio `@DataJpaTest` cuando se indique explícitamente).
- **Definición de terminado:** `make format` y `make check` (`coverage` + `lint` + `nullaway`) en verde, y `docs/api.md` / `AGENTS.md` actualizados en el mismo PR.

---

## P0 — Arranque

| # | Tarea | Estado |
|---|---|---|
| 0.1 | Completar `README.md`: nombre del grupo y usuarios `@github` de los 4 integrantes. | [~] |
| 0.2 | Setup local de cada integrante: correr `make setup` y validar `make doctor && make check` en verde. | [ ] |
| 0.3 | Proteger `main` y `develop` en GitHub (PR obligatorio + 1 review + checks) y agregar docentes si es privado. | [x] |
| 0.4 | **Modelo de dominio**: atributos canónicos, relaciones, índices y diagramas (`classDiagram` + `erDiagram`). | [x] |
| 0.5 | Completar `ARCHITECTURE.md`: descripción, actores, alcance, C4 nivel 1 y 2, capas de Fowler. | [x] |
| 0.6 | Base técnica: excepciones base, `GlobalExceptionHandler`, Docker + PostgreSQL 17, `Makefile`/`scripts/`, esqueletos de `docs/`. | [x] |

---

## P1 — Funcionalidad obligatoria (MVP)

| # | Tarea | Estado |
|---|---|---|
| 1.1 | **Catálogo de tags** (admin): crear, listar, renombrar, baja lógica (`deleted_at`) y reactivar. | [x] |
| 1.2 | **Piezas**: crear, obtener por id. | [x] |
| 1.3 | **Digitalizaciones**: agregar (URL única por pieza), listar, eliminar. | [x] |
| 1.4 | **Catalogación**: asociar/desasociar tags activos a una digitalización. | [x] |
| 1.5 | **Búsqueda de piezas**: filtros opcionales (`name`, `description`, rango de fechas, `tags` AND vía `Specification` + `EXISTS`), paginada. | [x] |
| 1.6 | **Bot de Telegram**: comandos `/buscar`, `/tags`, `/help` vía `RestClient` sin dependencias extra; desactivable por property. | [x] |
| 1.7 | Migraciones Flyway (`V1`) y datos semilla (`db/seed/V2`) portables entre H2 y PostgreSQL. | [x] |

---

## P2 — Calidad, estándares y entregables

| # | Tarea | Estado |
|---|---|---|
| 2.1 | `docs/api.md` completo: endpoints, request/response, códigos de error. | [x] |
| 2.2 | `docs/test.md`: recorrido de punta a punta con `curl` y bot de Telegram. | [x] |
| 2.3 | Diagramas de secuencia de los flujos principales **marcando la capa** de cada clase. | [x] |
| 2.4 | Revisar que los diagramas de clases y DB coincidan con el código final. | [x] |
| 2.5 | Fix CI `Lint` en `main` (`//hello world` en `TpApplication.java`) + `check-added-large-files --maxkb=2048`. | [x] |
| 2.6 | Estandarización de errores HTTP siguiendo **RFC 9457** centralizado en `errors/`. | [ ] |
| 2.7 | Edición de piezas y digitalizaciones (`PUT`). | [ ] |
| 2.8 | Robustez de búsqueda: ordenamiento configurable (`sort`) + tests reales de `PieceSpecifications` contra H2. | [ ] |
| 2.9 | Mejoras del Bot de Telegram (`/pieza <id>`, `/recientes`, límite 4096 chars) + tests de scheduler. | [ ] |
| 2.10 | Protección mínima de `/admin/**` por API Key (sin dependencias nuevas). | [ ] |
| 2.11 | Healthcheck (`/health`) + `HEALTHCHECK` en `Dockerfile`. | [ ] |
| 2.12 | Ensayo de evaluación grupal con `docs/test.md` en `make docker-up` + bot real. | [ ] |

---

## P3 — Extras del enunciado (opcionales)

| # | Tarea | Estado |
|---|---|---|
| 3.1 | Deploy en Render con PostgreSQL (`prod`). | [~] |
| 3.2 | Carga batch desde CSV (`POST /admin/import`). | [ ] |
| 3.3 | Etiquetado automático / OCR con servicio externo. | [ ] |
| 3.4 | Combinar 3.2 + 3.3 (auto-etiquetado opcional durante la importación CSV). | [ ] |

---

## Detalle técnico de tareas pendientes (guía para implementación)

### 2.6 — Estandarización de errores HTTP con RFC 9457 (`errors/`)

- **Objetivo:** reemplazar el contrato simple `{"error": "..."}` por respuestas estándar **RFC 9457 (Problem Details for HTTP APIs)** (`Content-Type: application/problem+json`) centralizadas en un paquete dedicado `ar.edu.unsam.ddso.tp.errors`.
- **Qué crear / modificar:**
  - Crear `ar.edu.unsam.ddso.tp.errors`:
    - `ErrorCode` (`enum`): códigos estables y explícitos (`RESOURCE_NOT_FOUND`, `TAG_DUPLICATE_NAME`, `TAG_INACTIVE`, `DIGITIZATION_DUPLICATE_URL`, `DOMAIN_RULE_VIOLATION`, `VALIDATION_ERROR`, `INVALID_PARAMETER`, `MALFORMED_REQUEST`, `INTERNAL_ERROR`).
    - `FieldValidationError` (`record(String field, String message)`).
    - `ProblemDetailFactory` (helper o componente sin estado): construye `org.springframework.http.ProblemDetail` (nativo de Spring, **sin agregar dependencias**) con `type` (`URI.create("urn:archivo-digital:error:" + code.slug())` o URL relativa `/errors/<slug>`), `title`, `status`, `detail`, `instance` (`URI.create(request.getRequestURI())`), más propiedades estándar `errorCode`, `timestamp` (`Instant.now()`) y `fieldErrors` (solo cuando aplica).
    - Mover `GlobalExceptionHandler` y `ResourceNotFoundException` de `exception/` a `errors/` (eliminar `exception/` cuando quede vacío).
  - Mantener las excepciones de dominio (`DomainException`, `ConflictDomainException`, `DuplicateTagNameException`, `DuplicateDigitizationUrlException`, `InactiveTagException`) en `model/exceptions/` (no mezclar familias; mapear cada subclase a su `ErrorCode` y status `400`/`409` en `GlobalExceptionHandler`).
- **Trampas a evitar:**
  - No crear una clase custom que duplique `ProblemDetail`; usar `org.springframework.http.ProblemDetail` + `ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem)`.
  - Nunca exponer stacktraces ni mensajes internos de excepciones inesperadas (`Exception.class` → `500` con detalle genérico).
  - En `GlobalExceptionHandler`, recibir `HttpServletRequest` (o extraer `requestURI` con helper null-safe para NullAway).
  - Verificar `spotbugs-exclude.xml` por si `ProblemDetailFactory` inyectado dispara `EI_EXPOSE_REP2` (mejor hacer `ProblemDetailFactory` con métodos estáticos `final class`, evitando inyección innecesaria).
- **Tests esperados:** `GlobalExceptionHandlerTest` en `src/test/java/ar/edu/unsam/ddso/tp/errors/` cubriendo TODOS los handlers (`404`, `409` para tag/URL duplicados, `400` para `InactiveTagException`/`DomainException`/`IllegalArgumentException`/`MethodArgumentNotValidException` con `fieldErrors`/`MethodArgumentTypeMismatchException`/`HttpMessageNotReadableException`, y `500` fallback) usando `MockHttpServletRequest` (sin `@SpringBootTest`).
- **Docs a actualizar:** `AGENTS.md` (paquete `errors/` en lugar de `exception/`), `ARCHITECTURE.md` (mapa de capas) y `docs/api.md` (sección "Convención de errores" con ejemplo RFC 9457).

### 2.7 — Edición de piezas y digitalizaciones (`PUT`)

- **Objetivo:** permitir corregir metadatos de una pieza existente (`PUT /pieces/{id}`) y la descripción de una digitalización (`PUT /pieces/{pieceId}/digitizations/{digitizationId}`) sin borrar ni recrear registros.
- **Qué crear / modificar:**
  - `model/Piece.java`: agregar `public void update(String name, @Nullable String description, LocalDate pieceDate)` reutilizando `validateName` y `normalizeDescription` (DRY, no duplicar validaciones).
  - `model/Digitization.java`: agregar `public void updateDescription(String description)` reutilizando `validateDescription`. No permitir cambiar `piece` ni romper unicidad de `url` (si se decide permitir editar `url`, delegar a `Piece` para validar unicidad).
  - `dto/`: `PieceUpdateRequestDTO(@NotBlank @Size(max = 200) String name, @Nullable @Size(max = 2000) String description, @NotNull LocalDate pieceDate)` y `DigitizationUpdateRequestDTO(@NotBlank @Size(max = 1000) String description)`.
  - `service/PieceService.java`: métodos `@Transactional` `updatePiece(Long id, PieceUpdateRequestDTO)` y `updateDigitization(Long pieceId, Long digitizationId, DigitizationUpdateRequestDTO)` que cargan la entidad (lanzando `ResourceNotFoundException`), invocan el método de negocio, persisten y devuelven DTO.
  - `controller/PieceController.java`: `PUT /pieces/{id}` (`200 OK`) y `PUT /pieces/{pieceId}/digitizations/{digitizationId}` (`200 OK`).
- **Trampas a evitar:**
  - No modificar `createdAt`; `updatedAt` se actualiza solo vía `@PreUpdate`.
  - No cambiar la lista `digitizations` al actualizar `Piece`.
  - No poner validaciones de dominio en `PieceService` ni en `PieceController`.
- **Tests esperados:** casos en `PieceTest`, `DigitizationTest` y `PieceServiceTest` (actualización exitosa, 404 inexistente, nombre/descripción en blanco rechazado).
- **Docs a actualizar:** `docs/api.md`.

### 2.8 — Robustez de búsqueda: `sort` configurable + tests reales de `PieceSpecifications`

- **Objetivo:** permitir elegir orden en `GET /pieces` de forma segura (whitelist) y cubrir con tests contra H2 el paquete `repository/` (hoy al 3,1% de cobertura).
- **Qué crear / modificar:**
  - `model/enums/PieceSortField.java` (o en `dto/`): `enum` con valores permitidos (`PIECE_DATE("pieceDate")`, `NAME("name")`, `CREATED_AT("createdAt")`) y dirección (`ASC`/`DESC`), con método de parseo seguro que lanza `DomainException` si llega un campo no permitido (evita *property injection* en `Sort.by(...)`).
  - `service/PieceSearchService.java` y `controller/PieceController.java`: aceptar query params opcionales `sortBy` (default `pieceDate`) y `sortDir` (default `desc`), manteniendo siempre `id DESC` como desempate determinístico para paginación estable.
  - Tests de repositorio: `PieceRepositorySearchTest` en `src/test/java/ar/edu/unsam/ddso/tp/repository/` usando `@DataJpaTest` (con H2 + Flyway `V1` + `V2` o datos creados en el test) que valide las consultas reales de `PieceSpecifications`:
    - filtro `name` y `description` case-insensitive (y que NO matchea texto que solo existe en `Digitization.description`);
    - filtro `fromDate` / `toDate` inclusive;
    - filtro `tags` con 2 tags repartidos en **2 digitalizaciones distintas** de la misma pieza (semántica AND sin filas duplicadas y `totalElements` exacto);
    - filtro por tag dado de baja lógica (`deleted_at != null`) sigue devolviendo la pieza;
    - ordenamiento `sortBy`/`sortDir` y paginado (`page`/`size`).
- **Trampas a evitar:**
  - En Spring Data JPA 4, **no usar `Specification.where(...)`** (deprecado/eliminado); mantener el estilo actual de `PieceSpecifications`.
  - Nunca hacer `JOIN` directo a `digitizations`/`tags` en el `Root<Piece>` sin `EXISTS` (rompería `COUNT` y duplicaría piezas).
  - Verificar que `@DataJpaTest` use el perfil `local` o H2 en memoria sin requerir PostgreSQL ni Docker.
- **Tests esperados:** `PieceRepositorySearchTest` + ampliación de `PieceSearchServiceTest` (whitelist válida/inválida, dirección válida/inválida).
- **Docs a actualizar:** `docs/api.md` (parámetros `sortBy` y `sortDir`).

### 2.9 — Bot de Telegram: comandos `/pieza <id>`, `/recientes`, truncamiento seguro y tests

- **Objetivo:** mejorar la experiencia del bot en la demo y cerrar la cobertura de `telegram/` (hoy 56%).
- **Qué crear / modificar:**
  - `telegram/TelegramBotService.java`:
    - Inyectar `PieceService` además de `PieceSearchService` y `TagService` (solo capa `service`, nunca repositorios).
    - Comando `/pieza <id>`: llama a `pieceService.getById(id)` y muestra la ficha completa; si el ID no es numérico o lanza `ResourceNotFoundException`, devuelve mensaje amigable.
    - Comando `/recientes`: devuelve la página 0 ordenada por fecha/recientes (sin filtros).
    - **Límite de 4096 caracteres** (límite estricto de Telegram `sendMessage`): crear helper `truncateToTelegramLimit(String text)` (ej. cortar en ≤ 4000 chars agregando `"\n... (resultado truncado, refiná la búsqueda)"`) para que nunca falle el `POST /sendMessage`.
    - Actualizar `/help` con los nuevos comandos.
- **Trampas a evitar:**
  - No agregar librerías externas de Telegram ni habilitar `telegram.bot.enabled=true` por defecto.
  - No poner lógica de negocio ni acceso a `PieceRepository` dentro de `telegram/`.
  - Mantener `TelegramRestGateway` como `final class` (SpotBugs `CT_CONSTRUCTOR_THROW`).
- **Tests esperados:**
  - Ampliar `TelegramBotServiceTest` (`/pieza` encontrado, `/pieza` inexistente, `/pieza` ID inválido, `/recientes`, truncamiento > 4096 chars).
  - Crear `TelegramPollingSchedulerTest` (mock de `TelegramGateway` y `TelegramBotService`: verifica que `nextOffset` avanza a `updateId + 1`, que no envía nada si no hay updates y que delega cada mensaje al bot).
- **Docs a actualizar:** `docs/test.md` (nuevos comandos del bot).

### 2.10 — Protección mínima de `/admin/**` por API Key (opcional, sin dependencias)

- **Objetivo:** proteger los endpoints bajo `/admin/**` sin incorporar Spring Security.
- **Qué crear / modificar:**
  - Propiedad `admin.api-key=${ADMIN_API_KEY:}` en `application-local.properties`, `application-prod.properties`, `docker-compose.yml` y `.env.example`.
  - Filtro `OncePerRequestFilter` (`AdminApiKeyFilter` en `controller/` o `config/`):
    - Solo aplica a paths que comienzan con `/admin/`.
    - Si `admin.api-key` está vacío/blank, deja pasar (no rompe el desarrollo local ni `docs/test.md` sin config).
    - Si está configurado, compara el header `X-Admin-Api-Key` en tiempo constante (`MessageDigest.isEqual`) y si falta o no coincide responde `401 Unauthorized` con el formato de error estándar del proyecto (RFC 9457 si 2.6 ya se mergeó).
- **Trampas a evitar:**
  - No agregar `spring-boot-starter-security` sin aprobación del grupo.
  - Nunca commitear una API key real en `application-*.properties` ni en `.env`.
  - Asegurar que `TpApplicationTests` siga pasando con `ADMIN_API_KEY` vacío.
- **Tests esperados:** `AdminApiKeyFilterTest` (clave vacía deja pasar, ruta pública `/pieces` deja pasar siempre, `/admin/tags` sin header → `401`, header incorrecto → `401`, header correcto → pasa al `FilterChain`).
- **Docs a actualizar:** `docs/api.md`, `README.md` y `.env.example`.

### 2.11 — Healthcheck y observabilidad básica

- **Objetivo:** exponer un endpoint de salud para Docker y Render que verifique conectividad con la base de datos.
- **Qué crear / modificar:**
  - Opción KISS sin dependencias nuevas: `HealthController` (`GET /health`) que ejecuta una consulta mínima (`SELECT 1` vía `JdbcTemplate`) y devuelve `200 OK` `{"status":"UP","database":"UP"}` o `503 Service Unavailable` si falla. *(Alternativa: `spring-boot-starter-actuator` si el grupo aprueba la dependencia).*
  - Agregar `HEALTHCHECK` en `Dockerfile` (usando `curl` o `wget` si existe en la imagen, o verificando la herramienta disponible en `eclipse-temurin:25-jre` antes de agregarla).
- **Trampas a evitar:**
  - Verificar que la imagen runtime `eclipse-temurin:25-jre` realmente incluya el binario usado en `HEALTHCHECK` (si no, el contenedor queda `unhealthy`).
  - No exponer credenciales ni detalles internos de la conexión en `/health`.
- **Tests esperados:** test unitario de `HealthControllerTest` (DB up → `200`, excepción → `503`).
- **Docs a actualizar:** `docs/api.md`.

### 2.12 — Ensayo de evaluación grupal

- **Objetivo:** verificar el flujo completo de [`docs/test.md`](docs/test.md) sobre `make docker-up` (PostgreSQL 17 real) + bot real de Telegram con `@BotFather`, y ensayar la defensa oral (cada integrante explica su test de service y un flujo que no implementó).

---

### Extras P3 (guía breve si se implementan)

- **3.1 Deploy en Render con PostgreSQL:** agregar `render.yaml` usando `Dockerfile`, `SPRING_PROFILES_ACTIVE=prod`, `SPRING_DATASOURCE_URL`/`USERNAME`/`PASSWORD` y `SPRING_FLYWAY_LOCATIONS=classpath:db/migration`; probar que `V1` corre limpio sobre PostgreSQL administrado y documentar URL + pasos en `README.md`.
- **3.2 Carga batch desde CSV (`POST /admin/import`):** crear `BatchImportService` + parser CSV puro en Java (respetando comillas y encabezados `piece_name,piece_description,piece_date,digitization_url,digitization_description,tags`) sin dependencias externas salvo aprobación; procesar fila por fila sin abortar todo por una fila inválida y devolver `BatchImportResponseDTO(int totalRows, int createdPieces, int createdDigitizations, List<BatchRowErrorDTO> errors)`. **Test obligatorio:** `BatchImportServiceTest` (archivo válido, fila inválida aislada, tag inactivo/inexistente reportado en `errors`, reutilización de pieza existente).
- **3.3 Etiquetado automático / OCR con servicio externo:** definir interfaz `AutoTaggingGateway` + implementación HTTP `RestClient` desactivable por property (`auto-tagging.enabled=false` por defecto, API key por variable de entorno) + `AutoTaggingService` que recibe sugerencias externas y **solo asocia los tags que existan activos en `TagRepository`** (respetando la regla del catálogo controlado). **Test obligatorio:** `AutoTaggingServiceTest` con mock del gateway.
- **3.4 Combinar 3.2 + 3.3:** flag opcional `?autoTag=true` en `POST /admin/import` que invoca `AutoTaggingService` sobre cada digitalización importada cuando el servicio está habilitado.

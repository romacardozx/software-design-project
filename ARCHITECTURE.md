# ARCHITECTURE.md

Documento transversal (no cambia por feature/iteración). Complementa a [`AGENTS.md`](AGENTS.md)
(convenciones de código) con la descripción del dominio y la arquitectura general del sistema.

## 1. Descripción general

**Archivo Digital** es una aplicación monolítica que implementa de forma acotada el flujo principal
del archivo documental de la Fundación Memoria Abierta: registrar piezas físicas y sus
digitalizaciones (URL de recurso + descripción), catalogar dichas digitalizaciones mediante un
catálogo controlado de tags administrable en tiempo de ejecución, y disponibilizar búsquedas
paginadas de piezas por fecha, nombre, descripción y tags tanto vía API REST como mediante un bot
de Telegram.

## 2. Actores y sistemas

| Actor / Sistema | Tipo | Rol e interacción |
|---|---|---|
| **Administrador** (`Admin`) | Persona | Administra el catálogo de tags en tiempo de ejecución (`/admin/tags`) vía API REST. |
| **Operador de Archivo** | Persona | Da de alta piezas, carga digitalizaciones y les asocia/quita tags vía API REST. |
| **Usuario Público** | Persona | Busca piezas y visualiza resultados paginados a través del bot de Telegram. |
| **Telegram (Bot API)** | Sistema externo | Recibe los comandos del usuario público, los entrega al bot y devuelve las respuestas. |

## 3. Alcance y fuera de alcance

**Dentro de alcance (MVP obligatorio):**
- Digitalización (API REST): alta y consulta de piezas; alta y listado de digitalizaciones asociadas.
- Catalogación (API REST): administración del catálogo de tags en ejecución; asociar/desasociar tags activos a digitalizaciones.
- Disponibilización (API REST): búsqueda paginada de **piezas** (no de digitalizaciones) por rango de fechas, nombre, descripción y tags, con índices para alto volumen.
- Visualización (Bot de Telegram): búsqueda y visualización de resultados usando el mismo service de búsqueda.

**Fuera de alcance:**
- Arquitectura distribuida o de microservicios (el sistema es un monolito con una única base de datos).
- Pantallas web / frontend (Digitalización, Catalogación y Disponibilización son exclusivamente APIs).
- Almacenamiento de archivos, transcodificación, streaming, CDN y sistemas legacy de ISW.
- Gestión de usuarios, login y autenticación (las rutas `/admin/**` quedan separadas para poder protegerlas luego).

## 4. Glosario de dominio

| Término | Código | Significado |
|---|---|---|
| Pieza | `Piece` | Material físico del archivo (nombre, descripción opcional, fecha original exacta). Es lo que se busca. |
| Digitalización | `Digitization` | Recurso digital asociado a una pieza (URL externa única por pieza + descripción). |
| Tag / etiqueta | `Tag` | Etiqueta del catálogo controlado (nombre único en minúsculas, baja lógica con `deleted_at`). |
| Administrador | `Admin` *(actor)* | Persona que modifica el catálogo de tags en ejecución. No es una entidad en la base de datos. |

## 5. Vista C4 — Contexto (Nivel 1)

```mermaid
flowchart TB
    classDef person fill:#08427b,stroke:#052e56,color:#ffffff
    classDef system fill:#1168bd,stroke:#0b4884,color:#ffffff
    classDef ext fill:#6c757d,stroke:#495057,color:#ffffff

    ADMIN["Administrador<br/>[Persona]<br/>Gestiona el catálogo de tags"]:::person
    OP["Operador de Archivo<br/>[Persona]<br/>Digitaliza y cataloga piezas"]:::person
    USER["Usuario Público<br/>[Persona]<br/>Busca piezas del archivo"]:::person

    TG["Telegram<br/>[Sistema Externo]<br/>App y Bot API"]:::ext
    SYS["Archivo Digital<br/>[Sistema]<br/>Piezas, digitalizaciones, tags y búsqueda"]:::system

    ADMIN -- "REST / JSON" --> SYS
    OP -- "REST / JSON" --> SYS
    USER -- "Comandos" --> TG
    TG -- "Bot API" --> SYS
```

## 6. Vista C4 — Contenedores (Nivel 2)

**Estilo arquitectónico:** Monolito con **Arquitectura en Capas (Capas de Fowler)**:
`controller` / `telegram` (presentación) → `service` (aplicación) → `model` (dominio) y
`repository` (acceso a datos).

```mermaid
flowchart TB
    classDef person fill:#08427b,stroke:#052e56,color:#ffffff
    classDef container fill:#438dd5,stroke:#2e6295,color:#ffffff
    classDef db fill:#2e6295,stroke:#1c3d5c,color:#ffffff
    classDef ext fill:#6c757d,stroke:#495057,color:#ffffff

    ADMIN["Administrador<br/>[Persona]"]:::person
    OP["Operador de Archivo<br/>[Persona]"]:::person
    USER["Usuario Público<br/>[Persona]"]:::person
    TG["Telegram<br/>[Sistema Externo]"]:::ext

    subgraph MONO["Archivo Digital (Monolito)"]
        APP["Aplicación Spring Boot<br/>Java 25 · Spring Boot 4<br/>API REST + Bot de Telegram"]:::container
        DB[("Base de Datos Relacional<br/>H2 local / PostgreSQL prod")]:::db
    end

    ADMIN -- "REST /admin/tags" --> APP
    OP -- "REST piezas y tags" --> APP
    USER -- "Consultas" --> TG
    TG -- "Bot API" --> APP
    APP -- "JPA / JDBC" --> DB
```

## 7. Diagrama de clases de dominio

```mermaid
classDiagram
    direction TB

    class AuditableEntity {
        <<MappedSuperclass>>
        -Instant createdAt
        -Instant updatedAt
    }

    class Piece {
        -Long id
        -String name
        -String description
        -LocalDate pieceDate
        +create(name, description, pieceDate)$ Piece
        +addDigitization(url, description) Digitization
        +removeDigitization(digitizationId) boolean
    }

    class Digitization {
        -Long id
        -String url
        -String description
        +create(piece, url, description)$ Digitization
        +addTag(tag) void
        +removeTag(tag) void
    }

    class Tag {
        -Long id
        -String name
        -Instant deletedAt
        +create(rawName)$ Tag
        +isActive() boolean
        +rename(newName) void
        +deactivate() void
        +activate() void
    }

    AuditableEntity <|-- Piece
    AuditableEntity <|-- Digitization
    AuditableEntity <|-- Tag
    Piece "1" *-- "0..*" Digitization : digitizations
    Digitization "0..*" --> "0..*" Tag : tags
```

## 8. Decisiones clave y próximos pasos

- **Fecha de pieza (`piece_date`):** exacta (`LocalDate`) y obligatoria (`NOT NULL`).
- **Auditoría canónica:** `created_at` y `updated_at` (`Instant` UTC) en las tres entidades.
- **Baja lógica de tags:** columna `deleted_at` en `tags` (`NULL` = activo), preservando la FK de `digitization_tags`.
- **Búsqueda:** texto (`LIKE` case-insensitive) solo sobre `Piece.name` y `Piece.description`; tags con semántica **AND** sobre las digitalizaciones de la pieza; resultados paginados.
- **Próximos pasos:** ver [`Backlog.md`](Backlog.md) (features P1 y specs).

## 9. Referencias

- Convenciones de código: [`AGENTS.md`](AGENTS.md).
- Especificación de la API: [`docs/api.md`](docs/api.md).
- Recorrido de prueba: [`docs/test.md`](docs/test.md).

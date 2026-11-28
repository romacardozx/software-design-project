# Backlog

Tareas del TP ordenadas por prioridad. Cada tarea = una rama + un PR (ver `AGENTS.md`).
Estado: `[ ]` pendiente · `[~]` en curso · `[x]` hecha.

- **P0** — sin esto no se puede arrancar.
- **P1** — obligatorio para aprobar (recorrido feliz completo).
- **P2** — calidad y entregables de `docs/` que se evalúan.
- **P3** — extras opcionales, solo con P0–P2 terminados.

## Orden y dependencias

```mermaid
flowchart LR
    S0[P0 Setup] --> S1[P0 Modelo de dominio]
    S1 --> S2[P0 Base técnica]
    S2 --> T[P1 Tags]
    S2 --> P[P1 Piezas]
    P --> D[P1 Digitalizaciones]
    T --> C[P1 Catalogación]
    D --> C
    C --> B[P1 Búsqueda]
    B --> BOT[P1 Bot Telegram]
    B --> DOC[P2 Docs y recorrido]
    BOT --> DOC
    DOC --> X[P3 Extras]
```

Tags y Piezas/Digitalizaciones se pueden hacer **en paralelo**.

## P0 — Arranque

| # | Tarea | Responsable | Estado |
|---|---|---|---|
| 0.1 | Completar `README.md`: nombre del grupo e integrantes (nombre + usuario de GitHub). | | [~] |
| 0.2 | Cada integrante: JDK 25 + `~/.m2/toolchains.xml` + `pre-commit install`; `make doctor && make test` en verde. | Todos | [ ] |
| 0.3 | Proteger `main` en GitHub (PR obligatorio + 1 review) y agregar a los docentes si el repo es privado. | | [x] |
| 0.4 | **Modelo de dominio**: acordar atributos y relaciones de `Piece`, `Digitization`, `Tag` (ver decisiones abiertas). Diagrama de clases + diagrama de DB en `docs/`. | Todos (discusión) | [x] |
| 0.5 | Completar `ARCHITECTURE.md`: descripción, actores, alcance, C4 nivel 1 y 2. | | [x] |
| 0.6 | Base técnica: estructura de paquetes, `GlobalExceptionHandler`, excepción base de "no encontrado", Docker + PostgreSQL, esqueleto de `docs/api.md` y `docs/test.md`. | | [x] |

## P1 — Funcionalidad obligatoria

Cada feature incluye: entidad, repositorio (JPA + en memoria), service, controller, DTOs,
**tests del service** y su sección en `docs/api.md`.

| # | Tarea | Responsable | Estado |
|---|---|---|---|
| 1.1 | **Catálogo de tags** (admin): crear, listar, renombrar y dar de baja. Nombre único. | | [x] |
| 1.2 | **Piezas**: crear, obtener por id, listar. | | [x] |
| 1.3 | **Digitalizaciones**: agregar a una pieza (URL válida + descripción), listar las de una pieza. | | [x] |
| 1.4 | **Catalogación**: asociar/desasociar tags a una digitalización. Solo tags existentes y activos en el catálogo. | | [x] |
| 1.5 | **Búsqueda de piezas**: filtros opcionales por rango de fechas, nombre, descripción y tags; resultado **paginado**; índices en DB. Spec con la estrategia de filtros. | | [x] |
| 1.6 | **Bot de Telegram**: comando de búsqueda que llama al service de búsqueda y muestra resultados (con paginado). Token por variable de entorno; desactivable por property. | | [x] |
| 1.7 | Migraciones iniciales (Flyway `V1`) y datos semilla (`db/seed/V2`) para `local` y Docker. | | [x] |

## P2 — Entregables de documentación y calidad

| # | Tarea | Responsable | Estado |
|---|---|---|---|
| 2.1 | `docs/api.md` completo: endpoints, request/response, códigos de error. | | [x] |
| 2.2 | `docs/test.md`: recorrido de punta a punta (crear tag → pieza → digitalización → taguear → buscar por API y por bot), con comandos `curl`. | | [x] |
| 2.3 | Diagramas de secuencia de los flujos principales (alta de digitalización, catalogación, búsqueda, bot) **marcando la capa** de cada clase. | | [x] |
| 2.4 | Revisar que los diagramas de clases y DB coincidan con el código final. | | [x] |
| 2.5 | Ensayo de evaluación: cada integrante explica su test de service y un flujo que no escribió. | Todos | [ ] |

## P3 — Extras (opcionales)

| # | Tarea | Estado |
|---|---|---|
| 3.1 | Deploy en Render con Postgres (perfil `prod`). | [ ] |
| 3.2 | Carga batch de piezas, digitalizaciones y tags desde un CSV. | [ ] |
| 3.3 | Etiquetado automático con servicio externo (OCR / reconocimiento de imágenes). | [ ] |
| 3.4 | Combinar 3.2 + 3.3. | [ ] |

## Reparto sugerido (4 integrantes)

Cada uno toma una feature P1 de punta a punta, así todos tienen commits de código y un test de
service propio:

| Integrante | Feature | Test de service |
|---|---|---|
| A | 1.1 Tags + 1.4 Catalogación | `TagServiceTest` / catalogación |
| B | 1.2 Piezas + 1.3 Digitalizaciones | `PieceServiceTest` |
| C | 1.5 Búsqueda + 1.7 `data.sql` | `PieceSearchServiceTest` |
| D | 1.6 Bot de Telegram | `TelegramBot*` (service de formateo/búsqueda) |

Las tareas P0 y P2 se reparten entre todos (cada diagrama lo revisa alguien que no lo hizo).

## Decisiones abiertas (resolver en 0.4 / specs)

- **Pieza**: ¿qué es "fecha"? (fecha del material original vs. fecha de alta). ¿Campos extra (tipo de material, código de inventario)?
- **Tags dados de baja**: ¿se borran o baja lógica? ¿Qué pasa con las digitalizaciones que ya los tienen?
- **Admin**: ¿alcanza con endpoints separados (`/admin/tags`) sin autenticación, o se agrega algo mínimo?
- **Búsqueda por tags**: ¿la pieza debe tener *todos* los tags pedidos o *alguno*? ¿Búsqueda por texto con `LIKE` / case-insensitive?
- **Estrategia de filtros combinados**: Spring Data `Specification` vs. consulta JPQL; justificar en la spec de 1.5.
- **Librería del bot**: requiere agregar una dependencia (ej. `telegrambots`); decidir en grupo antes de 1.6.

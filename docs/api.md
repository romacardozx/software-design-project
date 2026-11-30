# Especificación de la API REST — Archivo Digital

Base URL local: `http://localhost:8080`
Formato: `application/json` (UTF-8).

## Convención de errores (RFC 9457)

Todas las respuestas de error siguen el estándar **RFC 9457 (Problem Details for HTTP APIs)** con
`Content-Type: application/problem+json`:

```json
{
    "type": "urn:archivo-digital:error:tag-duplicate-name",
    "title": "Duplicate Tag Name",
    "status": 409,
    "detail": "Tag already exists with name: fotografia",
    "instance": "/admin/tags",
    "errorCode": "TAG_DUPLICATE_NAME",
    "timestamp": "2026-11-30T22:00:00Z"
}
```

En errores de validación de entrada (`@Valid`), se incluye además el arreglo `fieldErrors`:

```json
{
    "type": "urn:archivo-digital:error:validation-error",
    "title": "Validation Error",
    "status": 400,
    "detail": "name: must not be blank; pieceDate: must not be null",
    "instance": "/pieces",
    "errorCode": "VALIDATION_ERROR",
    "timestamp": "2026-11-30T22:00:00Z",
    "fieldErrors": [
        { "field": "name", "message": "must not be blank" },
        { "field": "pieceDate", "message": "must not be null" }
    ]
}
```

| Código HTTP | `errorCode` | Cuándo se devuelve |
|---|---|---|
| `400 Bad Request` | `VALIDATION_ERROR` | Error de validación de DTOs (`@Valid`), incluye `fieldErrors`. |
| `400 Bad Request` | `TAG_INACTIVE` | Intento de asociar un tag dado de baja lógica (`InactiveTagException`). |
| `400 Bad Request` | `DOMAIN_RULE_VIOLATION` | Violación de una regla de negocio (`DomainException`). |
| `400 Bad Request` | `INVALID_PARAMETER` | Parámetro con tipo o valor inválido (`IllegalArgumentException` / type mismatch). |
| `400 Bad Request` | `MALFORMED_REQUEST` | JSON mal formado o cuerpo ilegible. |
| `404 Not Found` | `RESOURCE_NOT_FOUND` | Recurso inexistente (`ResourceNotFoundException`). |
| `409 Conflict` | `TAG_DUPLICATE_NAME` | Ya existe un tag con el mismo nombre (`DuplicateTagNameException`). |
| `409 Conflict` | `DIGITIZATION_DUPLICATE_URL` | La pieza ya tiene una digitalización con esa URL (`DuplicateDigitizationUrlException`). |
| `409 Conflict` | `RESOURCE_CONFLICT` | Otros conflictos de dominio (`ConflictDomainException`). |
| `500 Internal Server Error` | `INTERNAL_ERROR` | Error inesperado (sin exponer detalles internos). |

---

## Salud del servicio

### `GET /health`
Verifica que la aplicación esté levantada (usado como `healthCheckPath` en despliegues).
- **200 OK:** `{"status": "UP"}`

---

## Catálogo de tags (Catalogación / Admin)

### `GET /tags`
Lista los tags **activos** del catálogo, ordenados alfabéticamente.
- **200 OK:** `TagResponseDTO[]`

### `GET /admin/tags?includeInactive=false`
Lista el catálogo de tags (`includeInactive=true` incluye tags dados de baja lógica).
- **200 OK:** `TagResponseDTO[]`

### `GET /admin/tags/{id}`
Obtiene un tag por ID.
- **200 OK:** `TagResponseDTO` · **404 Not Found**

### `POST /admin/tags`
Crea un tag en el catálogo (el nombre se normaliza a minúsculas sin espacios en los extremos).
- **Request:** `{"name": "Fotografía Histórica"}` (`@NotBlank`, máx. 50)
- **201 Created:** `TagResponseDTO`
- **400 Bad Request** (nombre inválido) · **409 Conflict** (nombre duplicado)

### `PUT /admin/tags/{id}`
Renombra un tag existente.
- **Request:** `{"name": "prensa-grafica"}`
- **200 OK:** `TagResponseDTO` · **400** · **404** · **409**

### `DELETE /admin/tags/{id}`
Da de baja lógica un tag (`deletedAt` seteado; conserva las asociaciones existentes en digitalizaciones).
- **200 OK:** `TagResponseDTO` (`active: false`) · **404**

### `PATCH /admin/tags/{id}/activate`
Reactiva un tag dado de baja (`deletedAt: null`).
- **200 OK:** `TagResponseDTO` (`active: true`) · **404**

```json
{
    "id": 1,
    "name": "fotografia",
    "active": true,
    "deletedAt": null,
    "createdAt": "2026-11-28T19:00:00Z",
    "updatedAt": "2026-11-28T19:00:00Z"
}
```

---

## Piezas y Digitalizaciones (Digitalización)

### `POST /pieces`
Da de alta una pieza física.
- **Request:**
  ```json
  {
      "name": "Afiche festival 1984",
      "description": "Afiche impreso en serigrafia",
      "pieceDate": "1984-09-12"
  }
  ```
  (`name`: `@NotBlank` máx. 200; `description`: opcional máx. 2000; `pieceDate`: `@NotNull`, formato `YYYY-MM-DD`).
- **201 Created:** `PieceResponseDTO` · **400 Bad Request**

### `GET /pieces/{id}`
Obtiene una pieza con sus digitalizaciones y tags asociados.
- **200 OK:** `PieceResponseDTO` · **404 Not Found**

### `GET /pieces/{pieceId}/digitizations`
Lista las digitalizaciones asociadas a una pieza.
- **200 OK:** `DigitizationResponseDTO[]` · **404 Not Found**

### `POST /pieces/{pieceId}/digitizations`
Asocia una nueva digitalización a una pieza (URL `http`/`https` única dentro de la pieza).
- **Request:**
  ```json
  {
      "url": "https://archivo.memoriaabierta.example/media/afiche-1984.jpg",
      "description": "Escaneo de alta resolucion"
  }
  ```
- **201 Created:** `DigitizationResponseDTO` · **400 Bad Request** (URL o descripción inválida) · **404 Not Found** · **409 Conflict** (URL duplicada en la pieza)

### `DELETE /pieces/{pieceId}/digitizations/{digitizationId}`
Elimina físicamente una digitalización (en cascada borra sus filas de `digitization_tags`).
- **204 No Content** · **404 Not Found**

---

## Catalogación (Tags ↔ Digitalizaciones)

### `POST /pieces/{pieceId}/digitizations/{digitizationId}/tags/{tagId}`
Asocia un tag **activo** del catálogo a una digitalización (idempotente).
- **200 OK:** `DigitizationResponseDTO`
- **400 Bad Request** (tag dado de baja) · **404 Not Found** (pieza, digitalización o tag inexistente)

### `DELETE /pieces/{pieceId}/digitizations/{digitizationId}/tags/{tagId}`
Quita un tag de una digitalización (idempotente: si el tag no estaba asociado, responde 200 sin cambios).
- **200 OK:** `DigitizationResponseDTO` · **404 Not Found**

---

## Búsqueda de piezas (Disponibilización)

### `GET /pieces`
Busca **piezas** (no digitalizaciones) con filtros opcionales combinables y resultado paginado,
ordenadas por `pieceDate DESC, id DESC`.

| Query param | Tipo | Descripción |
|---|---|---|
| `name` | `String` | Subcadena sin distinción de mayúsculas sobre `Piece.name`. |
| `description` | `String` | Subcadena sin distinción de mayúsculas sobre `Piece.description`. |
| `fromDate` | `YYYY-MM-DD` | Fecha mínima (`piece_date >= fromDate`). |
| `toDate` | `YYYY-MM-DD` | Fecha máxima (`piece_date <= toDate`). |
| `tags` | `String[]` | Lista de nombres de tags (repetibles o separados por coma, ej. `tags=fotografia,audio`). Semántica **AND**: la pieza debe reunir todos los tags pedidos entre sus digitalizaciones (incluye tags históricos dados de baja). |
| `page` | `int` | Página 0-based (default `0`). |
| `size` | `int` | Tamaño de página entre `1` y `100` (default `20`). |

- **200 OK:** `PageResponseDTO<PieceResponseDTO>`
  ```json
  {
      "content": [
          {
              "id": 1,
              "name": "Marcha por el retorno a la democracia",
              "description": "Registro fotografico y sonoro...",
              "pieceDate": "1983-12-10",
              "digitizations": [
                  {
                      "id": 1,
                      "url": "https://archivo.memoriaabierta.example/media/1983-marcha-foto-01.jpg",
                      "description": "Fotografia panoramica de la columna principal",
                      "tags": [],
                      "createdAt": "2026-11-28T19:00:00Z",
                      "updatedAt": "2026-11-28T19:00:00Z"
                  }
              ],
              "createdAt": "2026-11-28T19:00:00Z",
              "updatedAt": "2026-11-28T19:00:00Z"
          }
      ],
      "page": 0,
      "size": 20,
      "totalElements": 1,
      "totalPages": 1
  }
  ```
- **400 Bad Request:** `fromDate > toDate`, `page < 0` o `size` fuera de `[1, 100]`.

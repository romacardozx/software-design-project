# Recorrido de prueba de punta a punta

Secuencia de uso para verificar el flujo completo del Archivo Digital:
**crear tag → crear pieza → asociar digitalización → catalogar con el tag → buscar la pieza por API y por bot de Telegram**.

## 1. Levantar la aplicación

- **En local (H2 en memoria + Flyway V1/V2):**
  ```bash
  make run
  ```
- **Con Docker (Spring Boot + PostgreSQL 17):**
  ```bash
  make docker-up
  ```

La API escucha en `http://localhost:8080`. Al arrancar ya hay datos semilla (6 tags, 4 piezas, 5 digitalizaciones).

---

## 2. Recorrido feliz por API REST

### Paso 1 — Crear un tag en el catálogo (Admin)
```bash
curl -s -X POST http://localhost:8080/admin/tags \
  -H 'Content-Type: application/json' \
  -d '{"name": "Afiche"}' | jq .
```
Guardar el `id` devuelto (por ejemplo `TAG_ID=7`).

### Paso 2 — Crear una pieza (Digitalización)
```bash
curl -s -X POST http://localhost:8080/pieces \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Afiche festival por la democracia",
    "description": "Impreso en serigrafia para evento cultural",
    "pieceDate": "1984-09-12"
  }' | jq .
```
Guardar el `id` devuelto (por ejemplo `PIECE_ID=5`).

### Paso 3 — Asociar una digitalización a la pieza (Digitalización)
```bash
curl -s -X POST "http://localhost:8080/pieces/5/digitizations" \
  -H 'Content-Type: application/json' \
  -d '{
    "url": "https://archivo.memoriaabierta.example/media/afiche-1984.jpg",
    "description": "Escaneo completo frente"
  }' | jq .
```
Guardar el `id` devuelto (por ejemplo `DIG_ID=6`).

### Paso 4 — Catalogar la digitalización con el tag (Catalogación)
```bash
curl -s -X POST "http://localhost:8080/pieces/5/digitizations/6/tags/7" | jq .
```

### Paso 5 — Buscar la pieza por API (Disponibilización)

Por tag, nombre y rango de fechas:
```bash
curl -s "http://localhost:8080/pieces?name=afiche&tags=afiche&fromDate=1984-01-01&toDate=1984-12-31&page=0&size=10" | jq .
```

Búsqueda AND combinando tags repartidos en 2 digitalizaciones distintas (sobre los datos semilla):
```bash
curl -s "http://localhost:8080/pieces?tags=fotografia,audio" | jq .
```
Debe devolver la pieza *"Marcha por el retorno a la democracia"*.

### Paso 6 — Probar baja lógica de tag
```bash
# Dar de baja el tag 7
curl -s -X DELETE "http://localhost:8080/admin/tags/7" | jq .

# Ya no aparece en /tags (activos)
curl -s "http://localhost:8080/tags" | jq .

# Sigue pudiéndose buscar la pieza que ya lo tenía
curl -s "http://localhost:8080/pieces?tags=afiche" | jq .
```

---

## 3. Prueba desde el bot de Telegram (Visualización)

1. Crear un bot con `@BotFather` en Telegram y obtener el token.
2. Levantar la app con el bot habilitado:
   ```bash
   TELEGRAM_BOT_ENABLED=true TELEGRAM_BOT_TOKEN=<tu-token> make run
   ```
   *(O en Docker: configurar `TELEGRAM_BOT_ENABLED=true` y `TELEGRAM_BOT_TOKEN=...` en `.env` y correr `make docker-up`.)*
3. Enviar mensajes al bot en Telegram:
   - `/help` — muestra los comandos disponibles.
   - `/tags` — lista los tags activos del catálogo.
   - `/buscar afiche tag:afiche` — devuelve la pieza creada con la URL de su digitalización.
   - `/buscar tag:fotografia,audio desde:1980-01-01 pag:1` — prueba filtros combinados y paginación.

## Resumen

<!-- Qué cambia este PR y por qué. Referenciar tarea de Backlog.md o Issue (ej: Closes #12). -->

- Tarea del Backlog: `#...`

## Tipo de cambio

- [ ] Feature (`feat`)
- [ ] Fix (`fix`)
- [ ] Refactor / Calidad (`refactor` / `test`)
- [ ] Documentación / Infra (`docs` / `chore`)

## Checklist (según `AGENTS.md`)

- [ ] Sigue las **Capas de Fowler** (sin lógica de negocio en `controller`/`telegram`, DTOs como `record`).
- [ ] Incluye **tests unitarios** que cubren el cambio (y puedo explicar cada línea).
- [ ] `make format` y `make check` (`coverage` + `lint` + `nullaway`) pasan en local.
- [ ] Si agrega o cambia endpoints/flujos: `docs/api.md`, `docs/test.md` y/o diagramas actualizados en este mismo PR.
- [ ] Sin secretos ni archivos `.env` commiteados.

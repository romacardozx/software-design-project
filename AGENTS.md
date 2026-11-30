# AGENTS.md

Cómo trabajamos en este proyecto: qué hay que construir, cómo se organiza el código y qué reglas
siguen tanto las personas como los agentes de IA.

Para la descripción del dominio y la arquitectura general (actores, alcance, diagramas C4), ver
[`ARCHITECTURE.md`](ARCHITECTURE.md). Las consignas originales están en
[`docs/guidelines/`](docs/guidelines/) (el enunciado del TP de Diseño de Software es la fuente
de verdad; el caso de ISW es solo contexto).

## El TP en una página

Implementación **acotada** del caso "Archivo Digital" (Fundación Memoria Abierta). Grupo de 4.

| Etapa | Qué hace el sistema | Interfaz |
|---|---|---|
| Digitalización | Alta de una **pieza** (material físico) y asociación de **digitalizaciones** (URL de un recurso + descripción). | API REST |
| Catalogación | Asociar **tags** a las digitalizaciones. Los tags no son libres: salen de un catálogo que un administrador modifica en tiempo de ejecución. | API REST |
| Disponibilización | Búsqueda de **piezas** (no de digitalizaciones) por fecha, nombre, descripción y tags. Asumir que hay **muchas** piezas. | API REST |
| Visualización | Bot de Telegram que permite buscar y muestra los resultados. | Telegram |

Restricciones técnicas (no negociables):

- **Monolito**: un único componente desplegable y una única base de datos.
- Digitalización, Catalogación y Disponibilización son **APIs**, sin pantallas.
- **Capas de Fowler** con las convenciones, nombres y responsabilidades vistas en clase
  (ver [Paquetes](#paquetes)).
- No replicar la arquitectura distribuida de ISW.

Glosario código ↔ dominio (el código va en inglés):

| Dominio | Código |
|---|---|
| Pieza | `Piece` |
| Digitalización | `Digitization` |
| Tag / etiqueta | `Tag` |
| Administrador | `Admin` |

Extras opcionales (solo si lo obligatorio está completo y funcionando): deploy en Render con
Postgres, servicios externos de OCR/etiquetado, carga batch desde CSV.

## Reglas de evaluación que condicionan cómo trabajamos

- **La app tiene que funcionar**: como mínimo, el recorrido feliz completo de
  [`docs/test.md`](docs/test.md) (crear tag → crear pieza → crear digitalización → taguearla →
  buscar la pieza, también desde el bot).
- **La nota es individual.** Cada integrante:
  - tiene al menos un commit de **código** que aporte al trabajo (documentación sola no cuenta);
  - escribe al menos un **test unitario de un service** y tiene que poder explicarlo;
  - tiene que entender y poder defender cualquier parte del código y la documentación.
- Se puede (y se debe) usar IA, pero **se evalúa la comprensión**. Ver
  [Uso de IA](#uso-de-ia-humanos-y-agentes).
- Documentación **corta y discutida**: nada de markdowns generados de cientos de páginas.

## Entregables en el repo

- `README.md`: nombre del grupo, integrantes (nombre + usuario de GitHub) y cómo levantar la app.
- `docs/` debe contener:
  - diagrama de clases de dominio y diagrama(s) de arquitectura;
  - diagrama de base de datos;
  - diagramas de secuencia de los flujos principales, **marcando la capa de cada clase**;
  - `api.md`: especificación de la API web (endpoints, request/response, códigos de error);
  - `test.md`: secuencia de uso para probar todo el sistema de punta a punta.
- Diagramas en Mermaid dentro de los `.md` (versionables y revisables en los PR).
- El repo debe ser público o tener a los docentes agregados.
- `Obsidian-docs/` es un espacio personal de borradores, ignorado por git: nada del repo lo
  referencia. Lo que se acuerda ahí se publica, en versión final y corta, en `docs/`.

## Flujo de trabajo

### Spec → código → test

Cada feature arranca con una spec chica antes de escribir código:

1. `spec.md` (qué y por qué): historia de usuario, reglas de negocio, criterios de aceptación.
2. `plan.md` (cómo): entidades, endpoints, cambios en `docs/api.md` y diagramas afectados.
3. Implementación siguiendo las capas, con tests que cubran los criterios de aceptación.
4. Actualizar `docs/api.md`, `docs/test.md` y diagramas en el **mismo PR** que el código.

Las tareas viven en [`Backlog.md`](Backlog.md) (o el tablero del grupo), con responsable asignado.

### Git

- `main` y `develop` siempre verdes (GitHub Actions corre `test`, `coverage`, `lint` y
  `nullaway` en cada PR y push a `main` o `develop`).
- Una rama por tarea: `feature/<descripcion-corta>`, `fix/<...>`, `docs/<...>`.
- Commits con [Conventional Commits](https://www.conventionalcommits.org/):
  `feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`.
- Flujo: `feature/*` → PR → `develop` (integración) → PR → `main` (release). Nada de pushes
  directos a `develop` ni a `main`.
- Merge vía Pull Request con **al menos una revisión** de otro integrante.
- Cada uno commitea con su propio usuario (la autoría cuenta para la nota). Si se trabaja en
  pareja, usar `Co-authored-by:`.

## Uso de IA (humanos y agentes)

- La IA propone, **una persona revisa y es responsable** de lo que se mergea.
- Nada se mergea sin que el autor pueda explicarlo línea por línea.
- Los agentes deben respetar este archivo; si una convención no aplica o falta, preguntar antes de
  inventar una nueva.
- Los agentes no agregan dependencias, cambian la arquitectura (monolito, capas, stack) ni
  endurecen las reglas de calidad sin pedido explícito.
- Preferir cambios chicos y revisables a generar features enteras de una vez.
- Secretos (ej. token del bot de Telegram) **nunca** en el repo: variables de entorno.

## Stack

- Java 25 (LTS), Spring Boot (`spring-boot-starter-parent`).
- Persistencia: Spring Data JPA + H2 (in-memory, `spring.jpa.hibernate.ddl-auto=create-drop` en `local`).
- Lombok para reducir boilerplate en entidades.
- Testing: JUnit 5 + Mockito (`@ExtendWith(MockitoExtension.class)`), sin Spring context en los
  tests unitarios (mocks manuales, sin `@SpringBootTest` salvo el smoke test de la aplicación).

## Paquetes

Todo bajo `ar.edu.unsam.ddso.tp`, organizado por capa (no por feature):

- `controller` — `@RestController`, mapean HTTP a llamadas al `service`. Sin lógica de negocio.
- `telegram` — bot de Telegram. Es otra capa de **presentación** (como `controller`): traduce
  comandos/mensajes a llamadas al `service` y formatea los DTOs de respuesta. Sin lógica de
  negocio ni acceso a repositorios.
- `dto` — `record`s inmutables para requests/responses. Nunca se expone una entidad JPA directo
  en un controller.
- `model` — entidades `@Entity`. Contienen las reglas de negocio/invariantes del dominio (los
  métodos de negocio viven en la entidad, no en el service, cuando son invariantes propias del
  objeto).
  - `model/enums` — enums del dominio.
  - `model/exceptions` — excepciones de **reglas de negocio del dominio** (ej. violar un
    invariante). Extienden `RuntimeException`.
- `errors` — manejo centralizado de errores HTTP siguiendo **RFC 9457** (`ProblemDetail`,
  `application/problem+json`): `ErrorCode`, `FieldValidationError`, `ProblemDetailFactory`,
  excepciones de infraestructura/HTTP (`ResourceNotFoundException`) y `@RestControllerAdvice`
  (`GlobalExceptionHandler`).
- `repository` — interfaces de acceso a datos. Ver patrón abajo.
- `service` — orquestación: busca entidades, invoca las reglas de negocio del `model`, persiste,
  mapea a DTOs. Constructor injection siempre (no `@Autowired` en campos).

## Entidades (`model`)

- Anotadas con `@Entity`, `@Table(name = "...")` en snake_case plural.
- Lombok: `@Getter @Setter @NoArgsConstructor @AllArgsConstructor` en la clase — no escribir
  getters/setters a mano.
- `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)` para la PK.
- `BigDecimal` para montos, con `@Column(precision = 12, scale = 2)`.
- Las invariantes de negocio (ej. transferencias, validaciones de estado) son métodos de la
  propia entidad, que lanzan excepciones de `model/exceptions` cuando se violan.

## DTOs

- `record`, no clases. Un DTO por response/request, nombrados `<Algo>RequestDTO` / `<Algo>ResponseDTO`
  (sufijo `DTO` al final del nombre, ej. `ItemCreateRequestDTO`, `ItemResponseDTO`).
- Sin lógica; solo transporte de datos.

## Repositorios

Patrón para poder tener datos de prueba sin depender de la base real:

- Una interfaz de dominio en `repository` (ej. `ItemRepository`) con los métodos que necesita
  el `service`.
- Una implementación JPA (`XxxRepositoryJpa`) que extiende `JpaRepository` y la interfaz de
  dominio, activa con `@Profile({"local", "prod"})`.
- Una implementación en memoria (`XxxRepositoryEnMemoria`) para el perfil `test`, útil para
  levantar la app sin base de datos real y con datos hardcodeados de ejemplo.
- Los repositorios de Spring Data puro (sin necesidad de swap in-memory) son simplemente
  interfaces `extends JpaRepository<Entidad, Long>` con métodos derivados por nombre
  (`findByXxxOrderByYyyDesc`, etc.), sin `@Query` a menos que sea imprescindible.
- Búsqueda de piezas: como el enunciado pide asumir **muchas piezas**, los resultados se
  devuelven **paginados** y se definen índices sobre los campos filtrados. La estrategia para
  combinar filtros opcionales (fecha, nombre, descripción, tags) se decide y justifica en la spec
  de la feature antes de implementarla.

## Services

- Un `@Service` por agregado principal, constructor injection de sus repositorios.
- Métodos que mutan estado van con `@Transactional`.
- Métodos públicos separados con comentarios de sección (`// ---------- Consultas ----------`,
  `// ---------- Operaciones ----------`, `// ---------- Privados ----------`).
- El service busca la entidad (lanzando la excepción de "no encontrado" si falta), delega la
  regla de negocio a la entidad, persiste el resultado y mapea a DTO antes de devolver.

## Excepciones y manejo de errores

- Dos familias, no las mezclar:
  - `model/exceptions`: violación de una regla de negocio (ej. `DomainException`,
    `InactiveTagException`, `DuplicateTagNameException`).
  - `errors`: excepciones de recurso no encontrado / infraestructura (`ResourceNotFoundException`)
    y manejo HTTP centralizado en `GlobalExceptionHandler` (`@RestControllerAdvice`) que devuelve
    `ProblemDetail` según **RFC 9457** (`application/problem+json`) con `errorCode`, `timestamp` y
    `fieldErrors` cuando corresponde.
- Cada excepción de negocio lleva su propio constructor con el mensaje.

## Configuración

- `application.properties`: solo `spring.application.name` y `spring.profiles.active`.
- Un `application-<profile>.properties` por entorno (`local`, `prod`), con la config de
  datasource/JPA/Flyway de ese entorno. `local` usa H2 en memoria con consola habilitada y carga
  migraciones + seed (`db/migration`, `db/seed`); `prod` usa PostgreSQL vía variables de entorno,
  consola deshabilitada y solo `db/migration` por defecto (en Docker Compose se puede incluir
  `db/seed` vía `SPRING_FLYWAY_LOCATIONS`).
- El esquema se versiona con **Flyway** (`src/main/resources/db/migration/V*__*.sql`) y Hibernate
  corre en modo `ddl-auto=validate` para asegurar que entidades y migraciones coincidan. Los datos
  semilla viven en `src/main/resources/db/seed/`.
- El bot de Telegram toma su token de una variable de entorno y debe poder desactivarse (ej. por
  property) para que los tests y el smoke test no dependan de Telegram.

## Tests

- Unitarios con JUnit 5 + Mockito, sin levantar contexto de Spring:
  - `@ExtendWith(MockitoExtension.class)`, `@Mock` para los repositorios, se instancia el
    `service`/entidad a mano.
  - Comentarios `// Given`, `// When`, `// Then` para marcar las secciones del test (en inglés,
    como el resto del código).
  - `assertEquals`, `assertThrows` de `org.junit.jupiter.api.Assertions` (import estático).
- `XxxApplicationTests` con `@SpringBootTest` y un `contextLoads()` vacío como smoke test.
- Tests de entidades (reglas de negocio) separados de tests de service (orquestación).
- Recordatorio: **cada integrante** firma al menos un test de service.

## Estilo y calidad

- Formateo automático con `pre-commit` (`.pre-commit-config.yaml`):
  - `pretty-format-java --aosp` (google-java-format, estilo AOSP) — no discutir el formato,
    dejar que lo aplique el hook.
  - `trailing-whitespace`, `end-of-file-fixer`, `check-yaml/json/xml`, `pretty-format-json`,
    `pretty-format-yaml`.
  - `mvn checkstyle:check`, `mvn pmd:check`, `mvn spotbugs:check` como hooks locales.
- `checkstyle.xml` es un ruleset liviano a propósito (no exige Javadoc, permite líneas hasta 120
  columnas, no obliga `final` en parámetros): solo chequea imports, naming, buenas prácticas
  básicas (`EqualsHashCode`, `NeedBraces`, `HiddenField` con excepciones para constructor/setter).
  No endurecerlo sin que lo pida el usuario.
- **Cobertura (JaCoCo):** `make coverage` (`./mvnw verify`) genera el reporte en
  `target/site/jacoco/` y exige al menos **60% de líneas cubiertas** en `service` y `model`.
- **Null-safety (NullAway):** `make nullaway` (`./mvnw -Pnullaway clean compile`) analiza todo
  `ar.edu.unsam.ddso.tp` (solo código de producción) vía Error Prone. Todo parámetro, campo o
  retorno que pueda ser `null` debe anotarse con `@Nullable` (`org.jspecify.annotations.Nullable`,
  ya incluida por Spring). [`lombok.config`](lombok.config) marca el código generado con
  `@Generated` para que ni JaCoCo ni NullAway lo penalicen.
- **Todo el código va en inglés**: clases, campos,
  métodos, comentarios, mensajes de excepción, nombres de test. La documentación (este archivo,
  `README.md`, `ARCHITECTURE.md`, `spec.md`/`plan.md`, `docs/`) se mantiene en español.
- Imports: sin wildcard imports en código de producción (sí se usa `import static ... *` en
  tests para `Mockito`/`Assertions`).

## Definición de terminado

Una tarea está terminada cuando:

- [ ] `make coverage`, `make lint` y `make nullaway` pasan.
- [ ] `pre-commit run --all-files` se corrió, el formatter reescribió lo que hiciera falta y se
      revisó el diff.
- [ ] Los endpoints nuevos/modificados están en `docs/api.md` y, si cambian el recorrido, en
      `docs/test.md`.
- [ ] Los diagramas afectados (clases, DB, secuencia) están actualizados.
- [ ] El PR fue revisado por otro integrante y el autor puede explicar el cambio.

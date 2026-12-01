# Nombre Equipo

## Integrantes

| Nombre | Usuario GitHub |
|---|---|
| Roman Cardozo | `@...` |
| Valentino Geronzi | `@...` |
| Oriana Lutricuso | `@...` |
| Mateo Cava | `@...` |

# Forma de uso

```
src/main/java/ar/edu/unsam/ddso/tp/
└── TpApplication.java          # entry point
src/main/resources/
├── application.properties        # nombre de la app + perfil activo
├── application-local.properties  # H2 + Flyway (migration + seed) para desarrollo local
└── application-prod.properties   # PostgreSQL + Flyway para prod / Docker
src/test/java/ar/edu/unsam/ddso/tp/
└── TpApplicationTests.java       # smoke test (contextLoads)
```

## Inicio rápido por sistema operativo

Requisito único obligatorio: **JDK 25 (LTS)** (declarado en `~/.m2/toolchains.xml` porque el
`pom.xml` usa `maven-toolchains-plugin`). Los scripts de setup intentan configurarlo automáticamente.

### Linux / macOS / WSL2

```bash
make setup    # una sola vez: JDK 25/toolchains, pre-commit, .env y dependencias Maven
make run      # levanta la app en local (H2 + seed, consola en http://localhost:8080/h2-console)
make check    # corre tests + cobertura JaCoCo + lint + NullAway
make format   # corre todos los hooks de pre-commit
```

### Windows (PowerShell)

1. Abrir **PowerShell** en la raíz del repositorio (donde está `pom.xml`) y correr una sola vez:
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\setup.ps1
   ```
   *(Instala Eclipse Temurin 25 vía `winget` si falta, genera `%USERPROFILE%\.m2\toolchains.xml`,
   instala `pre-commit` si hay Python, crea `.env` y precarga `mvnw.cmd`. Si instaló JDK 25 recién,
   cerrar y volver a abrir PowerShell).*

2. Comandos diarios en Windows (equivalentes sin `make`):
   ```powershell
   .\mvnw.cmd spring-boot:run                                     # levantar la app (H2)
   .\mvnw.cmd verify                                              # tests + cobertura JaCoCo
   .\mvnw.cmd compile checkstyle:check pmd:check spotbugs:check   # lint (Checkstyle, PMD, SpotBugs)
   .\mvnw.cmd -Pnullaway clean compile                            # NullAway
   pre-commit run --all-files                                     # formato + checks
   docker compose up --build                                      # levantar app + PostgreSQL (opcional)
   ```

*(Si usás **WSL2** con Ubuntu en Windows, podés usar directamente los comandos de Linux con `make setup`).*

### Sin instalar dependencias locales

Si no querés (o no podés) instalar Java 25, Maven, Python ni PostgreSQL en tu PC, hay tres formas
de levantar y desarrollar el proyecto:

1. **GitHub Codespaces (cero instalaciones, solo navegador — ideal para PCs restringidas):**
   - Ir al repositorio en GitHub → botón **Code** → pestaña **Codespaces** → **Create codespace**.
   - Usa [`.devcontainer/devcontainer.json`](.devcontainer/devcontainer.json) (Ubuntu 24.04 + Temurin
     JDK 25 + Python 3.12 + Docker) y ejecuta `make setup` automáticamente al iniciar.
   - Una vez abierto, en la terminal del Codespace correr `make run` (puerto `8080` reenviado) o
     `make check`.

2. **Solo con Docker Compose (para levantar la app + PostgreSQL sin instalar Java ni Maven):**
   ```bash
   docker compose up --build
   ```
   El [`Dockerfile`](Dockerfile) compila con JDK 25 dentro del contenedor, aplica las migraciones y
   datos semilla de Flyway y expone la API en `http://localhost:8080`. Para apagar:
   `docker compose down` (o `docker compose down -v` para reiniciar la base desde cero).

3. **Dev Container en local (VS Code / IntelliJ + Docker):**
   - Abrir la carpeta del repo en VS Code (con la extensión *Dev Containers*) o IntelliJ y elegir
     **Reopen in Container**. Todo el desarrollo y los hooks corren dentro del contenedor.

### Configuración manual de `toolchains.xml` (si hace falta)

Si necesitás declararlo a mano en `~/.m2/toolchains.xml` (Linux/macOS) o
`%USERPROFILE%\.m2\toolchains.xml` (Windows), ajustando `jdkHome` a tu ruta local:

```xml
<toolchains>
  <toolchain>
    <type>jdk</type>
    <provides><version>25</version></provides>
    <configuration><jdkHome>/usr/lib/jvm/java-25-openjdk-amd64</jdkHome></configuration>
  </toolchain>
</toolchains>
```

Ejemplos de `jdkHome`: `/usr/lib/jvm/java-25-openjdk-amd64` (apt),
`/home/linuxbrew/.linuxbrew/opt/openjdk@25/libexec` (Homebrew en Linux) o
`C:\Program Files\Eclipse Adoptium\jdk-25...` (Windows). `make doctor` verifica el entorno.

## Comandos

Los comandos habituales están en el [`Makefile`](Makefile) agrupados por categoría (`make` o
`make help` muestra el menú completo; agregar `VERBOSE=1` para ver los logs completos de Maven):

| Comando | Qué hace |
|---|---|
| `make run` | Levanta la app con el perfil `local` (H2 in-memory, consola en `http://localhost:8080/h2-console`) |
| `make run-prod` | Levanta la app con el perfil `prod` (PostgreSQL, configurable por variables de entorno) |
| `make api-curl` | Menú interactivo en terminal para probar todos los endpoints y recorridos demo (`API_URL=https://...` o en `.env`) |
| `make docker-up` | Levanta PostgreSQL + la app compilada con Docker Compose |
| `make docker-db` | Levanta solo PostgreSQL en Docker (útil para correr la app desde el IDE con `PROFILE=prod`) |
| `make docker-logs` | Muestra los logs en vivo de Docker Compose |
| `make docker-down` | Baja los contenedores de Docker Compose |
| `make docker-clean` | Baja los contenedores y borra el volumen de datos de PostgreSQL |
| `make test` | Corre los tests con salida resumida |
| `make coverage` | Tests + tabla de cobertura JaCoCo (`target/site/jacoco/index.html`) + mínimo 60% en `service` y `model` |
| `make lint` | Checkstyle + PMD + SpotBugs |
| `make nullaway` | Análisis de null-safety con NullAway (Error Prone) |
| `make check` | Corre toda la suite de CI en local (`coverage` + `lint` + `nullaway`) |
| `make package` | Genera el jar en `target/` |
| `make format` | `pre-commit run --all-files` |
| `make clean` | Borra `target/` |
| `make setup` | Configura JDK 25/toolchains, `pre-commit`, `.env` y dependencias de Maven |
| `make doctor` | Verifica Java, toolchain 25, Docker y `pre-commit` |

## Base de datos y migraciones (Flyway)

- El esquema se versiona en `src/main/resources/db/migration/` (`V1__create_initial_schema.sql`) y Hibernate valida que las entidades coincidan (`ddl-auto=validate`).
- Los datos iniciales de ejemplo están en `src/main/resources/db/seed/V2__seed_initial_data.sql` (6 tags, 4 piezas, 5 digitalizaciones y asociaciones).
- `local` (H2) y `docker-compose.yml` (PostgreSQL) aplican `migration` + `seed` automáticamente; `prod` por defecto solo aplica `migration` (configurable vía `SPRING_FLYWAY_LOCATIONS`, ver [`.env.example`](.env.example)).

## Deploy en Render (PostgreSQL)

El repo incluye [`render.yaml`](render.yaml) (Blueprint de Render) listo para desplegar la app con
Docker + PostgreSQL 17 en el plan gratuito:

1. En [Render](https://render.com) → **New → Blueprint** → conectar este repositorio (rama `main`).
2. Render crea automáticamente la base `archivo-digital-db` y el servicio `archivo-digital`, vinculando
   `DB_HOST`, `DB_PORT`, `DB_NAME`, usuario y contraseña vía `fromDatabase`, usando `PORT` dinámico
   (`server.port=${PORT:8080}`) y límite de memoria `-XX:MaxRAMPercentage=70.0`.
3. El bot de Telegram viene habilitado en el Blueprint (`TELEGRAM_BOT_ENABLED=true`): solo hace falta
   cargar `TELEGRAM_BOT_TOKEN` en las variables de entorno del servicio (o pasar `TELEGRAM_BOT_ENABLED=false`
   si se desea desactivar).
   *(Nota del plan Free: el servicio se duerme tras 15 min sin tráfico HTTP y pausa el polling del
   bot hasta el próximo request; pegarle a `GET /health` lo despierta en ~30–50 s).*

## CI (GitHub Actions)

En cada PR y push a `main` o `develop` corren cuatro workflows independientes en `.github/workflows/`:

- **Test** (`test.yml`): corre `mvn test`.
- **Coverage** (`coverage.yml`): corre `mvn verify` (exige ≥ 60% de líneas en `service` y `model`), publica el resumen en el job y sube el reporte HTML de JaCoCo como artifact.
- **Lint** (`lint.yml`): Checkstyle, PMD, SpotBugs y formato con `pre-commit`.
- **NullAway** (`nullaway.yml`): compila con el perfil `-Pnullaway` (Error Prone + NullAway).
- **Docker** (`docker.yml`): valida `docker-compose.yml` y construye la imagen cuando cambian `Dockerfile`, `docker-compose.yml` o `pom.xml`.

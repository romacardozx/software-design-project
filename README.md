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
├── application-local.properties  # H2 + JPA para desarrollo local
└── application-prod.properties   # H2 + JPA para "prod"
src/test/java/ar/edu/unsam/ddso/tp/
└── TpApplicationTests.java       # smoke test (contextLoads)
```

## Requisitos

- **JDK 25** (LTS).
- El `pom.xml` usa `maven-toolchains-plugin`, así que Maven necesita saber dónde está el JDK 25.
  Declararlo en `~/.m2/toolchains.xml` (ajustar `jdkHome` a la ruta local):

  ```xml
  <toolchains>
    <toolchain>
      <type>jdk</type>
      <provides><version>25</version></provides>
      <configuration><jdkHome>/usr/lib/jvm/java-25-openjdk-amd64</jdkHome></configuration>
    </toolchain>
  </toolchains>
  ```

  Ejemplos de `jdkHome`: `/usr/lib/jvm/java-25-openjdk-amd64` (apt) o
  `/home/linuxbrew/.linuxbrew/opt/openjdk@25/libexec` (Homebrew en Linux).

- `make setup` automatiza la configuración inicial (detecta/configura JDK 25 en `~/.m2/toolchains.xml`, instala `pre-commit` + el git hook, crea `.env` desde `.env.example` y descarga las dependencias de Maven).
- `make doctor` verifica la versión de Java y que el toolchain esté declarado.

## Comandos

Los comandos habituales están en el [`Makefile`](Makefile) agrupados por categoría (`make` o
`make help` muestra el menú completo; agregar `VERBOSE=1` para ver los logs completos de Maven):

| Comando | Qué hace |
|---|---|
| `make run` | Levanta la app con el perfil `local` (H2 in-memory, consola en `http://localhost:8080/h2-console`) |
| `make run-prod` | Levanta la app con el perfil `prod` (PostgreSQL, configurable por variables de entorno) |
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

## CI (GitHub Actions)

En cada PR y push a `main` o `develop` corren cuatro workflows independientes en `.github/workflows/`:

- **Test** (`test.yml`): corre `mvn test`.
- **Coverage** (`coverage.yml`): corre `mvn verify` (exige ≥ 60% de líneas en `service` y `model`), publica el resumen en el job y sube el reporte HTML de JaCoCo como artifact.
- **Lint** (`lint.yml`): Checkstyle, PMD, SpotBugs y formato con `pre-commit`.
- **NullAway** (`nullaway.yml`): compila con el perfil `-Pnullaway` (Error Prone + NullAway).

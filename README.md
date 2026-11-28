# Nombre Equipo

Integrantes

nombre user_git
1
2
3
4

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

- `make doctor` verifica la versión de Java y que el toolchain esté declarado.

## Comandos

Los comandos habituales están en el [`Makefile`](Makefile) (`make help` lista todos):

| Comando | Qué hace |
|---|---|
| `make run` | Levanta la app con el perfil `local` (H2 in-memory, consola en `http://localhost:8080/h2-console`) |
| `make run-prod` | Levanta la app con el perfil `prod` |
| `make test` | Corre los tests (`./mvnw test`) |
| `make coverage` | Corre los tests, genera el reporte JaCoCo (`target/site/jacoco/index.html`) y valida mínimo de 60% en `service` y `model` |
| `make package` | Genera el jar en `target/` |
| `make lint` | Checkstyle + PMD + SpotBugs |
| `make nullaway` | Análisis de null-safety con NullAway (Error Prone) |
| `make format` | `pre-commit run --all-files` |
| `make clean` | Borra `target/` |

## CI (GitHub Actions)

En cada PR y push a `main` o `develop` corren cuatro workflows independientes en `.github/workflows/`:

- **Test** (`test.yml`): corre `mvn test`.
- **Coverage** (`coverage.yml`): corre `mvn verify` (exige ≥ 60% de líneas en `service` y `model`), publica el resumen en el job y sube el reporte HTML de JaCoCo como artifact.
- **Lint** (`lint.yml`): Checkstyle, PMD, SpotBugs y formato con `pre-commit`.
- **NullAway** (`nullaway.yml`): compila con el perfil `-Pnullaway` (Error Prone + NullAway).

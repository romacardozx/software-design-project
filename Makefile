# Archivo Digital — Comandos del proyecto.
# Ejecutar `make` (o `make help`) para ver las opciones agrupadas.
# Usar `VERBOSE=1` en cualquier target de Maven para ver el log completo (ej: `make test VERBOSE=1`).

MVN     ?= ./mvnw
PROFILE ?= local
RUNNER  := ./scripts/run-step.sh

.DEFAULT_GOAL := help
.PHONY: help run run-prod build package clean test coverage lint nullaway check format \
        api-curl docker-up docker-down docker-db docker-logs docker-clean setup doctor

##@ Aplicación

run: ## Levanta la app en local (H2 + Flyway + seed; ej: make run PROFILE=prod)
	@./scripts/mvnw-jdk25.sh spring-boot:run -Dspring-boot.run.profiles=$(PROFILE)

run-prod: ## Levanta la app con perfil prod (requiere PostgreSQL activo)
	@$(MAKE) --no-print-directory run PROFILE=prod

api-curl: ## Menú interactivo para probar las APIs (ej: make api-curl API_URL=https://...)
	@python3 ./scripts/api-demo.py $(API_URL) $(ARGS)

build: ## Compila el proyecto sin correr tests
	@$(RUNNER) build "Compilación" -- $(MVN) --batch-mode compile

package: ## Genera el .jar en target/ (ejecuta los tests)
	@$(RUNNER) package "Empaquetado (.jar)" -- $(MVN) --batch-mode package

clean: ## Elimina target/ y logs temporales
	@$(RUNNER) clean "Limpieza" -- $(MVN) --batch-mode clean

##@ Tests y Calidad

test: ## Corre los tests unitarios y el smoke test
	@$(RUNNER) test "Tests" -- $(MVN) --batch-mode test

coverage: ## Tests + tabla JaCoCo + chequeo mínimo (>= 60% en service y model)
	@$(RUNNER) coverage "Tests y cobertura (JaCoCo)" -- $(MVN) --batch-mode verify

lint: ## Corre Checkstyle, PMD y SpotBugs
	@$(RUNNER) lint "Análisis estático (Checkstyle, PMD, SpotBugs)" -- $(MVN) --batch-mode compile org.apache.maven.plugins:maven-checkstyle-plugin:check org.apache.maven.plugins:maven-pmd-plugin:check com.github.spotbugs:spotbugs-maven-plugin:check

nullaway: ## Análisis de null-safety con NullAway (Error Prone)
	@$(RUNNER) nullaway "Null-safety (NullAway)" -- $(MVN) --batch-mode -Pnullaway clean compile

check: ## Corre toda la suite de CI en local (coverage + lint + nullaway)
	@$(MAKE) --no-print-directory coverage
	@$(MAKE) --no-print-directory lint
	@$(MAKE) --no-print-directory nullaway

format: ## Formatea y valida archivos con pre-commit
	@bash -c 'source ./scripts/common.sh && use_toolchain_jdk25_if_needed && pre-commit run --all-files'

##@ Docker y Base de Datos

docker-up: ## Compila y levanta PostgreSQL + app en Docker Compose
	@docker compose up --build

docker-down: ## Detiene y remueve los contenedores de Docker Compose
	@docker compose down

docker-db: ## Levanta solo PostgreSQL en segundo plano (para correr la app en local)
	@docker compose up -d db

docker-logs: ## Muestra los logs en vivo de Docker Compose
	@docker compose logs -f

docker-clean: ## Baja los contenedores y borra el volumen de datos de PostgreSQL
	@docker compose down -v

##@ Entorno

setup: ## Configura JDK 25/toolchains, pre-commit, .env y dependencias Maven
	@./scripts/setup.sh

doctor: ## Verifica Java, toolchain 25 de Maven, Docker y pre-commit
	@./scripts/doctor.sh

help: ## Muestra esta ayuda
	@printf "\n\033[1;36mArchivo Digital — Comandos disponibles\033[0m\n"
	@printf "\033[2mTip: agregá VERBOSE=1 para ver logs completos (ej: make test VERBOSE=1)\033[0m\n"
	@awk 'BEGIN {FS = ":.*##"} \
		/^##@/ { printf "\n\033[1;33m%s\033[0m\n", substr($$0, 5) } \
		/^[a-zA-Z_-]+:.*?## / { printf "  \033[36m%-14s\033[0m %s\n", $$1, $$2 }' $(MAKEFILE_LIST)
	@printf "\n"

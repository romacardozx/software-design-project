# Comandos del proyecto. Ejecutar `make` (o `make help`) para ver la lista.

MVN     ?= ./mvnw
PROFILE ?= local

.DEFAULT_GOAL := help
.PHONY: help run run-prod test coverage build package clean lint nullaway format doctor

help: ## Muestra esta ayuda
	@grep -E '^[a-zA-Z_-]+:.*?## ' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-10s\033[0m %s\n", $$1, $$2}'

run: ## Levanta la app (perfil local por defecto; ej: make run PROFILE=prod)
	$(MVN) spring-boot:run -Dspring-boot.run.profiles=$(PROFILE)

run-prod: ## Levanta la app con el perfil prod
	$(MAKE) run PROFILE=prod

test: ## Corre los tests
	$(MVN) test

coverage: ## Tests + reporte JaCoCo (target/site/jacoco/index.html) + chequeo de minimo
	$(MVN) verify

build: ## Compila sin correr tests
	$(MVN) compile

package: ## Genera el jar en target/ (corre los tests)
	$(MVN) package

clean: ## Borra target/
	$(MVN) clean

lint: ## Corre checkstyle, PMD y SpotBugs
	$(MVN) compile checkstyle:check pmd:check spotbugs:check

nullaway: ## Analisis de nulls con NullAway (Error Prone)
	$(MVN) -Pnullaway clean compile

format: ## Corre los hooks de pre-commit sobre todo el repo
	pre-commit run --all-files

doctor: ## Verifica Java y la configuracion de toolchains de Maven
	@java -version
	@test -f $(HOME)/.m2/toolchains.xml \
		&& grep -q '<version>25</version>' $(HOME)/.m2/toolchains.xml \
		&& echo "OK: ~/.m2/toolchains.xml declara un JDK 25" \
		|| echo "FALTA: declarar el JDK 25 en ~/.m2/toolchains.xml (ver README)"

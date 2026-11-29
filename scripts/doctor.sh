#!/usr/bin/env bash
# Diagnostico rapido del entorno local de desarrollo.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"

ERRORS=0

print_header "Diagnóstico del entorno"

# 1. Toolchain JDK 25 de Maven (requisito principal)
JDK25_HOME="$(find_toolchain_jdk25 || true)"
TOOLCHAIN_OK=0
if [[ -n "$JDK25_HOME" ]]; then
    if [[ -x "$JDK25_HOME/bin/java" || -x "$JDK25_HOME/bin/java.exe" ]]; then
        TC_VER="$("$JDK25_HOME/bin/java" -version 2>&1 | head -1)"
        print_ok "Toolchain Maven JDK 25: ${JDK25_HOME} ${C_DIM}(${TC_VER})${C_RESET}"
        TOOLCHAIN_OK=1
    else
        print_fail "Toolchain JDK 25 apunta a una ruta inválida: ${JDK25_HOME}"
        ERRORS=$((ERRORS + 1))
    fi
else
    print_fail "Falta declarar JDK 25 en ~/.m2/toolchains.xml (corré 'make setup' o ver README.md)"
    ERRORS=$((ERRORS + 1))
fi

# 2. Java en PATH (informativo si ya existe toolchain valido)
if command -v java >/dev/null 2>&1; then
    JAVA_VER="$(java -version 2>&1 | head -1)"
    JAVA_MAJOR="$(java -version 2>&1 | awk -F'"' '/version/ {split($2, a, "."); print a[1]; exit}')"
    if [[ "$JAVA_MAJOR" == "25" ]]; then
        print_ok "Java en PATH: ${JAVA_VER}"
    else
        print_warn "Java en PATH es ${JAVA_VER} (los comandos de make usarán JDK 25 del toolchain automáticamente)"
    fi
elif [[ $TOOLCHAIN_OK -eq 1 ]]; then
    print_warn "Java no está en PATH (los comandos de make usarán JDK 25 del toolchain automáticamente)"
else
    print_fail "Java no encontrado en PATH"
    ERRORS=$((ERRORS + 1))
fi

# 3. Docker & Docker Compose (opcional)
if command -v docker >/dev/null 2>&1; then
    if docker compose version >/dev/null 2>&1; then
        DC_VER="$(docker compose version --short 2>/dev/null || echo 'ok')"
        print_ok "Docker Compose disponible ${C_DIM}(${DC_VER})${C_RESET}"
    else
        print_warn "Docker está instalado, pero falta el plugin 'docker compose'"
    fi
else
    print_warn "Docker no instalado (opcional si corrés solo en perfil local con H2)"
fi

# 4. pre-commit (opcional/recomendado)
if command -v pre-commit >/dev/null 2>&1; then
    PC_VER="$(pre-commit --version 2>/dev/null || echo 'ok')"
    print_ok "pre-commit disponible ${C_DIM}(${PC_VER})${C_RESET}"
else
    print_warn "pre-commit no instalado (necesario para 'make format')"
fi

printf "\n"
if [[ $ERRORS -eq 0 ]]; then
    print_ok "Entorno listo para trabajar."
else
    print_fail "Hay ${ERRORS} requisito(s) pendiente(s) arriba."
    exit 1
fi

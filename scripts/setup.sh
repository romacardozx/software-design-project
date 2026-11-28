#!/usr/bin/env bash
# Setup rapido del entorno local para empezar a trabajar.
# Idempotente: seguro de correr varias veces sin pisar configuraciones previas.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"

cd "$ROOT_DIR"

detect_jdk25() {
    # 1. Ya declarado y valido en toolchains.xml
    local existing
    existing="$(find_toolchain_jdk25 || true)"
    if [[ -n "$existing" && -x "$existing/bin/java" ]]; then
        echo "$existing"
        return 0
    fi

    # 2. JAVA_HOME actual si es 25
    if [[ -n "${JAVA_HOME:-}" && -x "${JAVA_HOME}/bin/java" ]]; then
        local major
        major="$("${JAVA_HOME}/bin/java" -version 2>&1 | awk -F'"' '/version/ {split($2, a, "."); print a[1]; exit}')"
        if [[ "$major" == "25" ]]; then
            echo "$JAVA_HOME"
            return 0
        fi
    fi

    # 3. Rutas habituales (Homebrew Linux/macOS, apt/Linux, SDKMAN, IntelliJ)
    local candidates=(
        "/home/linuxbrew/.linuxbrew/opt/openjdk@25/libexec"
        "/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home"
        "/usr/local/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home"
    )
    local glob_path
    for glob_path in \
        /usr/lib/jvm/java-25-openjdk* \
        /usr/lib/jvm/temurin-25* \
        "${HOME}/.sdkman/candidates/java/25"* \
        "${HOME}/.jdks/"*25*; do
        if [[ -d "$glob_path" ]]; then
            candidates+=("$glob_path")
        fi
    done

    local dir
    for dir in "${candidates[@]}"; do
        if [[ -x "$dir/bin/java" ]]; then
            echo "$dir"
            return 0
        fi
    done

    return 1
}

ensure_toolchains_xml() {
    local jdk_home="$1"
    local toolchains="${HOME}/.m2/toolchains.xml"
    mkdir -p "${HOME}/.m2"

    local current
    current="$(find_toolchain_jdk25 || true)"
    if [[ -n "$current" && -x "$current/bin/java" ]]; then
        print_ok "Toolchain Maven JDK 25 ya configurado (${current})"
        return 0
    fi

    if [[ ! -f "$toolchains" ]]; then
        cat >"$toolchains" <<EOF
<?xml version="1.0" encoding="UTF-8"?>
<toolchains>
  <toolchain>
    <type>jdk</type>
    <provides>
      <version>25</version>
    </provides>
    <configuration>
      <jdkHome>${jdk_home}</jdkHome>
    </configuration>
  </toolchain>
</toolchains>
EOF
        print_ok "Creado ~/.m2/toolchains.xml con JDK 25 (${jdk_home})"
    else
        # Inserta la entrada de JDK 25 antes de </toolchains> sin borrar otras versiones.
        local tmp_file
        tmp_file="$(mktemp)"
        awk -v jdk="$jdk_home" '
            /<\/toolchains>/ {
                print "  <toolchain>"
                print "    <type>jdk</type>"
                print "    <provides>"
                print "      <version>25</version>"
                print "    </provides>"
                print "    <configuration>"
                print "      <jdkHome>" jdk "</jdkHome>"
                print "    </configuration>"
                print "  </toolchain>"
            }
            { print }
        ' "$toolchains" >"$tmp_file"
        mv "$tmp_file" "$toolchains"
        print_ok "Agregado JDK 25 a ~/.m2/toolchains.xml (${jdk_home})"
    fi
}

setup_jdk25() {
    print_header "1. JDK 25 y Maven toolchains"
    local jdk_home
    jdk_home="$(detect_jdk25 || true)"

    if [[ -z "$jdk_home" ]] && command -v brew >/dev/null 2>&1; then
        print_info "JDK 25 no encontrado; instalando via Homebrew (openjdk@25)..."
        HOMEBREW_ASK=0 brew install openjdk@25
        jdk_home="$(detect_jdk25 || true)"
    fi

    if [[ -n "$jdk_home" ]]; then
        ensure_toolchains_xml "$jdk_home"
    else
        print_fail "No se encontro JDK 25. Instalalo (ej. Temurin 25 / brew install openjdk@25 / sdk install java 25-tem) y volve a correr 'make setup'."
        return 1
    fi
}

setup_pre_commit() {
    print_header "2. pre-commit (formato y hooks de Git)"
    if ! command -v pre-commit >/dev/null 2>&1; then
        if command -v brew >/dev/null 2>&1; then
            print_info "Instalando pre-commit via Homebrew..."
            HOMEBREW_ASK=0 brew install pre-commit
        elif command -v pipx >/dev/null 2>&1; then
            print_info "Instalando pre-commit via pipx..."
            pipx install pre-commit
        elif command -v pip3 >/dev/null 2>&1; then
            print_info "Instalando pre-commit via pip3..."
            pip3 install --user pre-commit
        else
            print_warn "No se pudo instalar pre-commit automaticamente (instala Homebrew, pipx o pip3)."
            return 0
        fi
    else
        print_ok "pre-commit ya instalado ($(pre-commit --version))"
    fi

    if command -v pre-commit >/dev/null 2>&1 && [[ -d .git ]]; then
        pre-commit install >/dev/null
        print_ok "Git hook instalado (.git/hooks/pre-commit)"
    fi
}

setup_env_file() {
    print_header "3. Archivo de entorno (.env)"
    if [[ -f .env ]]; then
        print_ok ".env ya existe (sin cambios)"
    elif [[ -f .env.example ]]; then
        cp .env.example .env
        print_ok ".env creado desde .env.example (ignorado por git)"
    fi
}

setup_maven_deps() {
    print_header "4. Dependencias de Maven"
    chmod +x ./mvnw
    "$SCRIPT_DIR/run-step.sh" setup "Descarga de dependencias Maven" -- ./mvnw --batch-mode dependency:go-offline
}

setup_jdk25
setup_pre_commit
setup_env_file
setup_maven_deps

"$SCRIPT_DIR/doctor.sh"

#!/usr/bin/env bash
# Setup rapido del entorno local para Linux, macOS, WSL2 y Git Bash.
# Idempotente y tolerante a fallos en herramientas opcionales (brew, pip3/PEP 668, Docker).

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"

cd "$ROOT_DIR"

ERRORS=0

to_maven_path() {
    local raw_path="$1"
    if command -v cygpath >/dev/null 2>&1; then
        cygpath -m "$raw_path"
    else
        echo "$raw_path"
    fi
}

has_java_bin() {
    local dir="$1"
    [[ -x "$dir/bin/java" || -x "$dir/bin/java.exe" ]]
}

detect_jdk25() {
    # 1. Ya declarado y valido en toolchains.xml
    local existing
    existing="$(find_toolchain_jdk25 || true)"
    if [[ -n "$existing" ]] && has_java_bin "$existing"; then
        echo "$existing"
        return 0
    fi

    # 2. JAVA_HOME actual si es 25
    if [[ -n "${JAVA_HOME:-}" ]] && has_java_bin "${JAVA_HOME}"; then
        local major
        major="$("${JAVA_HOME}/bin/java" -version 2>&1 | awk -F'"' '/version/ {split($2, a, "."); print a[1]; exit}')"
        if [[ "$major" == "25" ]]; then
            echo "$JAVA_HOME"
            return 0
        fi
    fi

    # 3. Rutas habituales (Homebrew Linux/macOS, apt/Linux, SDKMAN, IntelliJ, Git Bash/Windows)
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
        "${HOME}/.jdks/"*25* \
        "/c/Program Files/Eclipse Adoptium/jdk-25"* \
        "/c/Program Files/Java/jdk-25"*; do
        if [[ -d "$glob_path" ]]; then
            candidates+=("$glob_path")
        fi
    done

    local dir
    for dir in "${candidates[@]}"; do
        if has_java_bin "$dir"; then
            echo "$dir"
            return 0
        fi
    done

    return 1
}

ensure_toolchains_xml() {
    local jdk_home
    jdk_home="$(to_maven_path "$1")"
    local toolchains="${HOME}/.m2/toolchains.xml"
    mkdir -p "${HOME}/.m2"

    local current
    current="$(find_toolchain_jdk25 || true)"
    if [[ -n "$current" ]] && has_java_bin "$current"; then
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
    elif grep -q '<version>25</version>' "$toolchains"; then
        print_warn "~/.m2/toolchains.xml ya declara version 25 con otra ruta; revisalo manualmente."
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
        print_info "JDK 25 no encontrado; intentando instalar via Homebrew (openjdk@25)..."
        if HOMEBREW_ASK=0 brew install openjdk@25; then
            jdk_home="$(detect_jdk25 || true)"
        else
            print_warn "Fallo la instalacion automatica con Homebrew."
        fi
    fi

    if [[ -n "$jdk_home" ]]; then
        ensure_toolchains_xml "$jdk_home"
    else
        print_fail "No se encontro JDK 25. Instalalo (ej. Temurin 25 / brew install openjdk@25 / sdk install java 25-tem) y volve a correr 'make setup'."
        ERRORS=$((ERRORS + 1))
    fi
}

setup_pre_commit() {
    print_header "2. pre-commit (formato y hooks de Git)"
    if ! command -v pre-commit >/dev/null 2>&1; then
        local installed=0
        if command -v brew >/dev/null 2>&1; then
            print_info "Instalando pre-commit via Homebrew..."
            if HOMEBREW_ASK=0 brew install pre-commit; then
                installed=1
            fi
        elif command -v pipx >/dev/null 2>&1; then
            print_info "Instalando pre-commit via pipx..."
            if pipx install pre-commit; then
                installed=1
            fi
        elif command -v pip3 >/dev/null 2>&1; then
            print_info "Intentando instalar pre-commit via pip3..."
            if pip3 install --user pre-commit 2>/dev/null; then
                installed=1
            else
                print_warn "pip3 rechazo la instalacion (PEP 668 / entorno administrado). Instala pre-commit con 'sudo apt install pre-commit', 'pipx install pre-commit' o 'brew install pre-commit'."
            fi
        else
            print_warn "No se encontro brew, pipx ni pip3 para instalar pre-commit automaticamente (opcional; necesario para 'make format')."
        fi
        if [[ $installed -eq 0 ]] && ! command -v pre-commit >/dev/null 2>&1; then
            return 0
        fi
    else
        print_ok "pre-commit ya instalado ($(pre-commit --version))"
    fi

    if command -v pre-commit >/dev/null 2>&1 && [[ -d .git ]]; then
        if pre-commit install >/dev/null 2>&1; then
            print_ok "Git hook instalado (.git/hooks/pre-commit)"
        else
            print_warn "No se pudo instalar el hook de git (.git/hooks/pre-commit)."
        fi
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
    if [[ $ERRORS -gt 0 ]]; then
        print_warn "Saltado hasta que JDK 25 este instalado."
        return 0
    fi
    chmod +x ./mvnw
    if ! "$SCRIPT_DIR/run-step.sh" setup "Descarga de dependencias Maven" -- ./mvnw --batch-mode dependency:go-offline; then
        print_warn "No se pudieron precargar dependencias Maven (revisa tu conexion a internet)."
    fi
}

setup_jdk25
setup_pre_commit
setup_env_file
setup_maven_deps

"$SCRIPT_DIR/doctor.sh" || exit 1
exit "$ERRORS"

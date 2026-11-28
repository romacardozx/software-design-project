#!/usr/bin/env bash
# Utilidades compartidas de formato y entorno para los scripts del Makefile.

set -euo pipefail

if [[ -t 1 && -z "${NO_COLOR:-}" ]]; then
    C_RESET=$'\033[0m'
    C_BOLD=$'\033[1m'
    C_DIM=$'\033[2m'
    C_CYAN=$'\033[36m'
    C_GREEN=$'\033[32m'
    C_YELLOW=$'\033[33m'
    C_RED=$'\033[31m'
    C_BLUE=$'\033[34m'
else
    C_RESET=""
    C_BOLD=""
    C_DIM=""
    C_CYAN=""
    C_GREEN=""
    C_YELLOW=""
    C_RED=""
    C_BLUE=""
fi

print_header() {
    printf "\n%s%s▸ %s%s\n" "$C_BOLD" "$C_CYAN" "$1" "$C_RESET"
}

print_ok() {
    printf "  %s✓%s %s\n" "$C_GREEN" "$C_RESET" "$1"
}

print_warn() {
    printf "  %s⚠%s %s\n" "$C_YELLOW" "$C_RESET" "$1"
}

print_fail() {
    printf "  %s✗%s %s\n" "$C_RED" "$C_RESET" "$1"
}

print_info() {
    printf "  %s%s%s\n" "$C_DIM" "$1" "$C_RESET"
}

# Busca la ruta del JDK 25 en ~/.m2/toolchains.xml si existe.
find_toolchain_jdk25() {
    local toolchains="${HOME}/.m2/toolchains.xml"
    [[ -f "$toolchains" ]] || return 1

    awk '
        /<toolchain>/ { in_tc=1; ver=""; home="" }
        in_tc && /<version>/ {
            gsub(/.*<version>|<\/version>.*/, "")
            gsub(/^[ \t]+|[ \t]+$/, "")
            ver=$0
        }
        in_tc && /<jdkHome>/ {
            gsub(/.*<jdkHome>|<\/jdkHome>.*/, "")
            gsub(/^[ \t]+|[ \t]+$/, "")
            home=$0
        }
        /<\/toolchain>/ {
            if (ver == "25" && home != "") { print home; exit 0 }
            in_tc=0
        }
    ' "$toolchains"
}

# Si el JAVA_HOME actual no es JDK 25 (ej. shell con JDK 26), apunta al JDK 25 del toolchain
# para evitar errores de bytecode en plugins que no usan maven-toolchains (como SpotBugs).
use_toolchain_jdk25_if_needed() {
    local jdk25
    jdk25="$(find_toolchain_jdk25 || true)"
    if [[ -n "$jdk25" && -x "$jdk25/bin/java" ]]; then
        local current_major=""
        if command -v java >/dev/null 2>&1; then
            current_major="$(java -version 2>&1 | awk -F'"' '/version/ {split($2, a, "."); print a[1]; exit}')"
        fi
        if [[ "$current_major" != "25" ]]; then
            export JAVA_HOME="$jdk25"
            export PATH="$jdk25/bin:$PATH"
        fi
    fi
}

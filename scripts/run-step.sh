#!/usr/bin/env bash
# Ejecuta un paso de Maven/calidad con salida limpia y resumida.
# Uso: scripts/run-step.sh <modo> <titulo> -- <comando...>
# Modos: test | coverage | lint | nullaway | build | package | clean | generic
# Pasar VERBOSE=1 para ver la salida completa sin filtrar.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"

MODE="${1:?Falta modo}"
TITLE="${2:?Falta titulo}"
shift 2
if [[ "${1:-}" == "--" ]]; then
    shift
fi

use_toolchain_jdk25_if_needed

if [[ "${VERBOSE:-0}" == "1" ]]; then
    print_header "$TITLE (verbose)"
    exec "$@"
fi

LOG_DIR="${TMPDIR:-/tmp}/archivo-digital-make"
mkdir -p "$LOG_DIR"
LOG_FILE="$LOG_DIR/${MODE}.log"

print_header "$TITLE"

START_NS="$(date +%s%N 2>/dev/null || date +%s)"
set +e
"$@" >"$LOG_FILE" 2>&1
EXIT_CODE=$?
set -e
END_NS="$(date +%s%N 2>/dev/null || date +%s)"

if [[ "$START_NS" =~ ^[0-9]{13,}$ && "$END_NS" =~ ^[0-9]{13,}$ ]]; then
    ELAPSED_MS=$(( (END_NS - START_NS) / 1000000 ))
    ELAPSED="$(awk -v ms="$ELAPSED_MS" 'BEGIN { printf "%.1fs", ms / 1000 }')"
else
    ELAPSED="$(( END_NS - START_NS ))s"
fi

print_test_summary() {
    local class_lines
    class_lines="$(grep -E '\[INFO\] Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+, Time elapsed:.*-- in ' "$LOG_FILE" || true)"
    if [[ -n "$class_lines" ]]; then
        while IFS= read -r line; do
            local cls stats
            cls="${line##*-- in }"
            cls="${cls##*.}"
            stats="$(echo "$line" | sed -E 's/.*Tests run: ([0-9]+), Failures: ([0-9]+), Errors: ([0-9]+), Skipped: ([0-9]+), Time elapsed: ([^ ]+ s).*/\1 tests · \5/')"
            if echo "$line" | grep -qE 'Failures: [1-9]|Errors: [1-9]'; then
                print_fail "${cls} — ${stats}"
            else
                print_ok "${cls} ${C_DIM}(${stats})${C_RESET}"
            fi
        done <<< "$class_lines"
    fi

    local flyway_line
    flyway_line="$(grep -E 'Successfully applied [0-9]+ migration|Schema .* is up to date' "$LOG_FILE" | tail -1 || true)"
    if [[ -n "$flyway_line" ]]; then
        local fw_msg
        fw_msg="$(echo "$flyway_line" | sed -E 's/.*: (Successfully applied .*|Schema .*)/\1/')"
        print_info "Flyway: ${fw_msg}"
    fi

    local total_line
    total_line="$(grep -E '^\[INFO\] Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' "$LOG_FILE" | tail -1 || true)"
    if [[ -n "$total_line" ]]; then
        print_info "${total_line#\[INFO\] }"
    fi
}

print_coverage_table() {
    local csv="target/site/jacoco/jacoco.csv"
    [[ -f "$csv" ]] || return 0

    printf "\n  %s%-38s %10s %8s%s\n" "$C_BOLD" "Paquete" "Líneas" "Cobertura" "$C_RESET"
    printf "  %s\n" "----------------------------------------------------------"
    awk -F, 'NR > 1 { missed[$2] += $8; covered[$2] += $9 }
        END {
            for (p in covered) {
                total = missed[p] + covered[p]
                pct = total ? 100 * covered[p] / total : 0
                printf "  %-38s %4d/%-5d %7.1f%%\n", p, covered[p], total, pct
                tm += missed[p]; tc += covered[p]
            }
            t = tm + tc
            printf "  ----------------------------------------------------------\n"
            printf "  %-38s %4d/%-5d %7.1f%%\n", "Total", tc, t, t ? 100 * tc / t : 0
        }' "$csv"
    printf "\n"
    print_info "Reporte HTML: target/site/jacoco/index.html"
}

print_lint_summary() {
    local cs
    cs="$(grep -E 'You have [0-9]+ Checkstyle violation' "$LOG_FILE" | tail -1 || true)"
    [[ -n "$cs" ]] && print_ok "Checkstyle: ${cs#\[INFO\] }"
    grep -q -- '--- pmd:.*:check' "$LOG_FILE" && print_ok "PMD: sin violaciones"
    local sb
    sb="$(grep -E 'BugInstance size is [0-9]+' "$LOG_FILE" | tail -1 || true)"
    [[ -n "$sb" ]] && print_ok "SpotBugs: 0 bugs"
}

print_error_excerpt() {
    printf "\n"
    # Filtra warnings ruidosos del JDK 25/Maven y muestra los errores concretos.
    grep -E '^\[ERROR\]|^\[WARNING\] Rule violated|\[NullAway\]|FAILURE|<<< FAILURE|<<< ERROR|Checkstyle violation|PMD Failure|BugInstance' "$LOG_FILE" \
        | grep -vE 'To see the full stack trace|Re-run Maven using|For more information about the errors|\[Help [0-9]+\]|^\[ERROR\] $' \
        | head -n 40 \
        | sed 's/^/  /' || true
    printf "\n"
    print_info "Log completo: ${LOG_FILE}  (o re-ejecutá con VERBOSE=1)"
}

if [[ $EXIT_CODE -eq 0 ]]; then
    case "$MODE" in
        test)
            print_test_summary
            ;;
        coverage)
            print_test_summary
            print_coverage_table
            if grep -q 'All coverage checks have been met' "$LOG_FILE"; then
                print_ok "Umbral JaCoCo cumplido (>= 60% en service y model)"
            fi
            ;;
        lint)
            print_lint_summary
            ;;
        nullaway)
            compiled="$(grep -E 'Compiling [0-9]+ source file' "$LOG_FILE" | tail -1 || true)"
            [[ -n "$compiled" ]] && print_info "${compiled#\[INFO\] }"
            print_ok "NullAway: sin errores de null-safety"
            ;;
        package)
            jar_file="$(find target -maxdepth 1 -name '*.jar' ! -name '*.original' 2>/dev/null | head -1 || true)"
            [[ -n "$jar_file" ]] && print_info "Artefacto: ${jar_file}"
            ;;
        *)
            ;;
    esac
    print_ok "${TITLE} completado ${C_DIM}(${ELAPSED})${C_RESET}"
    exit 0
else
    case "$MODE" in
        test|coverage)
            print_test_summary
            ;;
        *)
            ;;
    esac
    print_fail "${TITLE} falló ${C_DIM}(${ELAPSED})${C_RESET}"
    print_error_excerpt
    exit "$EXIT_CODE"
fi

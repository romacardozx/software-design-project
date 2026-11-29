#!/usr/bin/env bash
# Ejecuta ./mvnw asegurando que JAVA_HOME apunte al JDK 25 del toolchain si existe.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=scripts/common.sh
source "$SCRIPT_DIR/common.sh"

use_toolchain_jdk25_if_needed
exec ./mvnw "$@"

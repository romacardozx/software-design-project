#!/usr/bin/env python3
"""Interactive terminal client for demonstrating Archivo Digital REST APIs."""

from __future__ import annotations

import json
import os
import re
import shlex
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path
from typing import Any

DEFAULT_API_URL = "http://localhost:8080"
REQUEST_TIMEOUT_SECONDS = 60


class Colors:
    def __init__(self, enabled: bool) -> None:
        self.reset = "\033[0m" if enabled else ""
        self.bold = "\033[1m" if enabled else ""
        self.dim = "\033[2m" if enabled else ""
        self.red = "\033[31m" if enabled else ""
        self.green = "\033[32m" if enabled else ""
        self.yellow = "\033[33m" if enabled else ""
        self.blue = "\033[34m" if enabled else ""
        self.magenta = "\033[35m" if enabled else ""
        self.cyan = "\033[36m" if enabled else ""


USE_COLOR = sys.stdout.isatty() and os.environ.get("NO_COLOR") is None
C = Colors(USE_COLOR)

JSON_TOKEN_RE = re.compile(
    r'(?P<key>"(?:\\.|[^"\\])*")(?=\s*:)'
    r'|(?P<str>"(?:\\.|[^"\\])*")'
    r"|(?P<num>-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?)"
    r"|(?P<bool>true|false)"
    r"|(?P<null>null)"
)


def load_dotenv_api_url() -> str | None:
    env_path = Path.cwd() / ".env"
    if not env_path.is_file():
        return None
    for raw_line in env_path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        if key.strip() == "API_URL":
            cleaned = value.strip().strip('"').strip("'")
            if cleaned:
                return cleaned
    return None


def resolve_initial_url(cli_args: list[str]) -> str:
    for arg in cli_args:
        if arg.startswith("http://") or arg.startswith("https://"):
            return arg.rstrip("/")
    env_url = os.environ.get("API_URL", "").strip()
    if env_url:
        return env_url.rstrip("/")
    dotenv_url = load_dotenv_api_url()
    if dotenv_url:
        return dotenv_url.rstrip("/")
    return DEFAULT_API_URL


def colorize_json(text: str) -> str:
    if not USE_COLOR:
        return text

    def replace(match: re.Match[str]) -> str:
        if match.group("key"):
            return f"{C.cyan}{match.group(0)}{C.reset}"
        if match.group("str"):
            return f"{C.green}{match.group(0)}{C.reset}"
        if match.group("num"):
            return f"{C.yellow}{match.group(0)}{C.reset}"
        if match.group("bool") or match.group("null"):
            return f"{C.magenta}{match.group(0)}{C.reset}"
        return match.group(0)

    return JSON_TOKEN_RE.sub(replace, text)


def method_badge(method: str) -> str:
    color_map = {
        "GET": C.cyan,
        "POST": C.green,
        "PUT": C.yellow,
        "PATCH": C.magenta,
        "DELETE": C.red,
    }
    color = color_map.get(method, C.bold)
    return f"{C.bold}{color}{method:<6}{C.reset}"


def status_badge(code: int, reason: str) -> str:
    if 200 <= code < 300:
        color = C.green
    elif 400 <= code < 500:
        color = C.yellow
    else:
        color = C.red
    return f"{C.bold}{color}{code} {reason}{C.reset}"


def build_curl(method: str, url: str, payload: dict[str, Any] | None) -> str:
    parts = ["curl", "-i", "-X", method, shlex.quote(url)]
    if payload is not None:
        parts.extend(["-H", shlex.quote("Content-Type: application/json")])
        parts.extend(["-d", shlex.quote(json.dumps(payload, ensure_ascii=False))])
    return " ".join(parts)


class ApiDemoClient:
    def __init__(self, base_url: str) -> None:
        self.base_url = base_url.rstrip("/")
        self.last_tag_id: str = "1"
        self.last_piece_id: str = "1"
        self.last_digitization_id: str = "1"
        self.last_curl: str | None = None

    def request(
        self,
        method: str,
        path: str,
        query: list[tuple[str, str]] | None = None,
        payload: dict[str, Any] | None = None,
    ) -> tuple[int | None, Any]:
        url = f"{self.base_url}{path}"
        if query:
            encoded = urllib.parse.urlencode(query, doseq=True)
            if encoded:
                url = f"{url}?{encoded}"

        self.last_curl = build_curl(method, url, payload)

        print()
        print(f"{C.dim}{'─' * 72}{C.reset}")
        print(f"▸ {method_badge(method)} {C.bold}{url}{C.reset}")
        if payload is not None:
            pretty_req = json.dumps(payload, indent=2, ensure_ascii=False)
            print(f"{C.dim}Request body:{C.reset}")
            print(colorize_json(pretty_req))

        data = (
            json.dumps(payload, ensure_ascii=False).encode("utf-8")
            if payload is not None
            else None
        )
        headers = {"Accept": "application/json, application/problem+json"}
        if data is not None:
            headers["Content-Type"] = "application/json"

        req = urllib.request.Request(url, data=data, headers=headers, method=method)
        start = time.perf_counter()

        try:
            with urllib.request.urlopen(req, timeout=REQUEST_TIMEOUT_SECONDS) as resp:
                elapsed_ms = (time.perf_counter() - start) * 1000
                status = resp.status
                reason = resp.reason or ""
                content_type = resp.headers.get("Content-Type", "-")
                raw_body = resp.read().decode("utf-8", errors="replace")
        except urllib.error.HTTPError as err:
            elapsed_ms = (time.perf_counter() - start) * 1000
            status = err.code
            reason = err.reason or ""
            content_type = err.headers.get("Content-Type", "-") if err.headers else "-"
            raw_body = err.read().decode("utf-8", errors="replace")
        except urllib.error.URLError as err:
            elapsed_ms = (time.perf_counter() - start) * 1000
            print(
                f"{C.red}{C.bold}✗ Error de conexión ({elapsed_ms:.0f} ms):{C.reset} {err.reason}"
            )
            print(f"{C.dim}  Verificá que la app esté levantada en {self.base_url}{C.reset}")
            print(f"{C.dim}{'─' * 72}{C.reset}")
            return None, None

        print(
            f"◂ {status_badge(status, reason)}  "
            f"{C.dim}({elapsed_ms:.0f} ms · {content_type}){C.reset}"
        )

        parsed: Any = None
        if raw_body.strip():
            try:
                parsed = json.loads(raw_body)
                pretty = json.dumps(parsed, indent=2, ensure_ascii=False)
                print(colorize_json(pretty))
            except json.JSONDecodeError:
                print(raw_body)
        else:
            print(f"{C.dim}(sin contenido){C.reset}")
        print(f"{C.dim}{'─' * 72}{C.reset}")
        return status, parsed

    def prompt(self, label: str, default: str = "") -> str:
        hint = f" [{C.dim}{default}{C.reset}]" if default else ""
        value = input(f"  {label}{hint}: ").strip()
        return value if value else default

    def prompt_optional(self, label: str) -> str:
        return input(f"  {label} [{C.dim}vacío = omitir{C.reset}]: ").strip()

    # ---------- Endpoint handlers ----------

    def health(self) -> None:
        self.request("GET", "/health")

    def admin_stats(self) -> None:
        self.request("GET", "/admin/stats")

    def list_public_tags(self) -> None:
        self.request("GET", "/tags")

    def admin_list_tags(self) -> None:
        include = self.prompt("includeInactive (true/false)", "false")
        self.request("GET", "/admin/tags", query=[("includeInactive", include)])

    def admin_get_tag(self) -> None:
        tag_id = self.prompt("tagId", self.last_tag_id)
        self.request("GET", f"/admin/tags/{tag_id}")

    def admin_create_tag(self) -> None:
        name = self.prompt("name", "expediente-demo")
        status, body = self.request("POST", "/admin/tags", payload={"name": name})
        if status == 201 and isinstance(body, dict) and "id" in body:
            self.last_tag_id = str(body["id"])

    def admin_rename_tag(self) -> None:
        tag_id = self.prompt("tagId", self.last_tag_id)
        name = self.prompt("nuevo name", "expediente-renombrado")
        self.request("PUT", f"/admin/tags/{tag_id}", payload={"name": name})

    def admin_deactivate_tag(self) -> None:
        tag_id = self.prompt("tagId", self.last_tag_id)
        self.request("DELETE", f"/admin/tags/{tag_id}")

    def admin_activate_tag(self) -> None:
        tag_id = self.prompt("tagId", self.last_tag_id)
        self.request("PATCH", f"/admin/tags/{tag_id}/activate")

    def create_piece(self) -> None:
        name = self.prompt("name", "Expediente Histórico Demo")
        description = self.prompt("description", "Registro de prueba para la demo")
        piece_date = self.prompt("pieceDate (AAAA-MM-DD)", "1983-12-10")
        payload = {"name": name, "description": description, "pieceDate": piece_date}
        status, body = self.request("POST", "/pieces", payload=payload)
        if status == 201 and isinstance(body, dict) and "id" in body:
            self.last_piece_id = str(body["id"])

    def get_piece(self) -> None:
        piece_id = self.prompt("pieceId", self.last_piece_id)
        self.request("GET", f"/pieces/{piece_id}")

    def list_digitizations(self) -> None:
        piece_id = self.prompt("pieceId", self.last_piece_id)
        self.request("GET", f"/pieces/{piece_id}/digitizations")

    def add_digitization(self) -> None:
        piece_id = self.prompt("pieceId", self.last_piece_id)
        url = self.prompt("url", "https://archivo.memoriaabierta.org.ar/demo/doc-01.pdf")
        description = self.prompt("description", "Escaneo completo en PDF")
        status, body = self.request(
            "POST",
            f"/pieces/{piece_id}/digitizations",
            payload={"url": url, "description": description},
        )
        if status == 201 and isinstance(body, dict) and "id" in body:
            self.last_digitization_id = str(body["id"])

    def remove_digitization(self) -> None:
        piece_id = self.prompt("pieceId", self.last_piece_id)
        dig_id = self.prompt("digitizationId", self.last_digitization_id)
        self.request("DELETE", f"/pieces/{piece_id}/digitizations/{dig_id}")

    def add_tag_to_digitization(self) -> None:
        piece_id = self.prompt("pieceId", self.last_piece_id)
        dig_id = self.prompt("digitizationId", self.last_digitization_id)
        tag_id = self.prompt("tagId", self.last_tag_id)
        self.request("POST", f"/pieces/{piece_id}/digitizations/{dig_id}/tags/{tag_id}")

    def remove_tag_from_digitization(self) -> None:
        piece_id = self.prompt("pieceId", self.last_piece_id)
        dig_id = self.prompt("digitizationId", self.last_digitization_id)
        tag_id = self.prompt("tagId", self.last_tag_id)
        self.request("DELETE", f"/pieces/{piece_id}/digitizations/{dig_id}/tags/{tag_id}")

    def search_pieces(self) -> None:
        query: list[tuple[str, str]] = []
        name = self.prompt_optional("name")
        if name:
            query.append(("name", name))
        description = self.prompt_optional("description")
        if description:
            query.append(("description", description))
        from_date = self.prompt_optional("fromDate (AAAA-MM-DD)")
        if from_date:
            query.append(("fromDate", from_date))
        to_date = self.prompt_optional("toDate (AAAA-MM-DD)")
        if to_date:
            query.append(("toDate", to_date))
        raw_tags = self.prompt_optional("tags (separados por coma, ej: fotografia,audio)")
        if raw_tags:
            for tag in raw_tags.split(","):
                clean = tag.strip()
                if clean:
                    query.append(("tags", clean))
        page = self.prompt("page", "0")
        size = self.prompt("size", "5")
        query.append(("page", page))
        query.append(("size", size))
        self.request("GET", "/pieces", query=query)

    # ---------- Guided demo flows ----------

    def run_happy_path(self) -> None:
        suffix = str(int(time.time()))[-5:]
        tag_name = f"demo-{suffix}"
        print(f"\n{C.bold}{C.green}▶ Recorrido feliz completo (docs/test.md){C.reset}")

        print(f"\n{C.bold}1/7 · Health check{C.reset}")
        status, _ = self.request("GET", "/health")
        if status != 200:
            return

        print(f"\n{C.bold}2/7 · Crear tag '{tag_name}' en el catálogo (Admin){C.reset}")
        status, tag_body = self.request("POST", "/admin/tags", payload={"name": tag_name})
        if status != 201 or not isinstance(tag_body, dict):
            return
        self.last_tag_id = str(tag_body["id"])

        print(f"\n{C.bold}3/7 · Dar de alta una pieza (Digitalización){C.reset}")
        status, piece_body = self.request(
            "POST",
            "/pieces",
            payload={
                "name": f"Juicio Demo {suffix}",
                "description": "Expediente creado durante la demostración en vivo",
                "pieceDate": "1985-04-22",
            },
        )
        if status != 201 or not isinstance(piece_body, dict):
            return
        self.last_piece_id = str(piece_body["id"])

        print(f"\n{C.bold}4/7 · Asociar una digitalización a la pieza #{self.last_piece_id}{C.reset}")
        status, dig_body = self.request(
            "POST",
            f"/pieces/{self.last_piece_id}/digitizations",
            payload={
                "url": f"https://archivo.memoriaabierta.org.ar/demo/{suffix}.pdf",
                "description": "Copia digitalizada en alta resolución",
            },
        )
        if status != 201 or not isinstance(dig_body, dict):
            return
        self.last_digitization_id = str(dig_body["id"])

        print(
            f"\n{C.bold}5/7 · Catalogar digitalización #{self.last_digitization_id} "
            f"con tag #{self.last_tag_id} ('{tag_name}'){C.reset}"
        )
        self.request(
            "POST",
            f"/pieces/{self.last_piece_id}/digitizations/"
            f"{self.last_digitization_id}/tags/{self.last_tag_id}",
        )

        print(f"\n{C.bold}6/7 · Buscar piezas por tag '{tag_name}' (Disponibilización){C.reset}")
        self.request("GET", "/pieces", query=[("tags", tag_name), ("page", "0"), ("size", "5")])

        print(f"\n{C.bold}7/7 · Consultar estadísticas del archivo{C.reset}")
        self.request("GET", "/admin/stats")

    def run_error_showcase(self) -> None:
        print(f"\n{C.bold}{C.yellow}▶ Demo de errores estandarizados (RFC 9457){C.reset}")

        print(f"\n{C.bold}1/3 · 404 Not Found — Pieza inexistente{C.reset}")
        self.request("GET", "/pieces/999999")

        print(f"\n{C.bold}2/3 · 400 Validation Error — Campos inválidos (@Valid){C.reset}")
        self.request("POST", "/pieces", payload={"name": "", "pieceDate": None})

        print(f"\n{C.bold}3/3 · 409 Conflict — Tag duplicado{C.reset}")
        self.request("POST", "/admin/tags", payload={"name": "fotografia"})

    def change_url(self) -> None:
        new_url = self.prompt("Nueva API_URL", self.base_url).rstrip("/")
        if new_url:
            self.base_url = new_url

    def show_last_curl(self) -> None:
        if not self.last_curl:
            print(f"\n{C.yellow}Todavía no ejecutaste ningún request.{C.reset}")
            return
        print(f"\n{C.bold}Último comando curl:{C.reset}")
        print(f"  {C.cyan}{self.last_curl}{C.reset}")


def print_menu(client: ApiDemoClient) -> None:
    print()
    print(f"{C.bold}{C.cyan}╔══════════════════════════════════════════════════════════════════════╗{C.reset}")
    print(f"{C.bold}{C.cyan}║{C.reset}  {C.bold}Archivo Digital — API Demo CLI{C.reset}                                      {C.bold}{C.cyan}║{C.reset}")
    print(f"{C.bold}{C.cyan}╚══════════════════════════════════════════════════════════════════════╝{C.reset}")
    print(f"  {C.dim}URL actual:{C.reset} {C.bold}{C.green}{client.base_url}{C.reset}")
    print(
        f"  {C.dim}IDs en sesión:{C.reset} "
        f"tagId={C.yellow}{client.last_tag_id}{C.reset} · "
        f"pieceId={C.yellow}{client.last_piece_id}{C.reset} · "
        f"digitizationId={C.yellow}{client.last_digitization_id}{C.reset}"
    )
    print()
    print(f"  {C.bold}{C.yellow}Salud & Admin{C.reset}")
    print(f"   1) {method_badge('GET')} /health                                    Salud del servicio")
    print(f"   2) {method_badge('GET')} /admin/stats                               Estadísticas del archivo")
    print()
    print(f"  {C.bold}{C.yellow}Catálogo de Tags (Catalogación / Admin){C.reset}")
    print(f"   3) {method_badge('GET')} /tags                                      Listar tags activos")
    print(f"   4) {method_badge('GET')} /admin/tags                                Listar tags (con inactivos)")
    print(f"   5) {method_badge('GET')} /admin/tags/{{id}}                           Obtener tag por ID")
    print(f"   6) {method_badge('POST')} /admin/tags                                Crear tag")
    print(f"   7) {method_badge('PUT')} /admin/tags/{{id}}                           Renombrar tag")
    print(f"   8) {method_badge('DELETE')} /admin/tags/{{id}}                           Desactivar tag (baja lógica)")
    print(f"   9) {method_badge('PATCH')} /admin/tags/{{id}}/activate                  Reactivar tag")
    print()
    print(f"  {C.bold}{C.yellow}Piezas & Digitalizaciones (Digitalización / Catalogación){C.reset}")
    print(f"  10) {method_badge('POST')} /pieces                                    Crear pieza")
    print(f"  11) {method_badge('GET')} /pieces/{{id}}                               Obtener pieza por ID")
    print(f"  12) {method_badge('GET')} /pieces/{{pieceId}}/digitizations            Listar digitalizaciones")
    print(f"  13) {method_badge('POST')} /pieces/{{pieceId}}/digitizations            Agregar digitalización")
    print(f"  14) {method_badge('DELETE')} /pieces/{{pieceId}}/digitizations/{{digId}}    Eliminar digitalización")
    print(f"  15) {method_badge('POST')} /pieces/{{pId}}/digitizations/{{dId}}/tags/{{tId}} Asociar tag")
    print(f"  16) {method_badge('DELETE')} /pieces/{{pId}}/digitizations/{{dId}}/tags/{{tId}} Quitar tag")
    print()
    print(f"  {C.bold}{C.yellow}Búsqueda (Disponibilización){C.reset}")
    print(f"  17) {method_badge('GET')} /pieces?...                                Buscar piezas (filtros + paginación)")
    print()
    print(f"  {C.bold}{C.green}Demos guiadas & utilidades{C.reset}")
    print(f"   {C.bold}f{C.reset}) ▶ Recorrido feliz completo (crear tag → pieza → dig → taguear → buscar)")
    print(f"   {C.bold}e{C.reset}) ▶ Demo de errores RFC 9457 (404, 400 @Valid, 409 conflicto)")
    print(f"   {C.bold}c{C.reset})   Mostrar comando curl del último request")
    print(f"   {C.bold}u{C.reset})   Cambiar API_URL")
    print(f"   {C.bold}q{C.reset})   Salir")
    print()


def main(argv: list[str]) -> int:
    url = resolve_initial_url(argv)
    client = ApiDemoClient(url)

    if "--happy-path" in argv:
        client.run_happy_path()
        return 0
    if "--errors" in argv:
        client.run_error_showcase()
        return 0
    if "--list" in argv:
        print_menu(client)
        return 0

    actions = {
        "1": client.health,
        "2": client.admin_stats,
        "3": client.list_public_tags,
        "4": client.admin_list_tags,
        "5": client.admin_get_tag,
        "6": client.admin_create_tag,
        "7": client.admin_rename_tag,
        "8": client.admin_deactivate_tag,
        "9": client.admin_activate_tag,
        "10": client.create_piece,
        "11": client.get_piece,
        "12": client.list_digitizations,
        "13": client.add_digitization,
        "14": client.remove_digitization,
        "15": client.add_tag_to_digitization,
        "16": client.remove_tag_from_digitization,
        "17": client.search_pieces,
        "f": client.run_happy_path,
        "e": client.run_error_showcase,
        "c": client.show_last_curl,
        "u": client.change_url,
    }

    while True:
        print_menu(client)
        try:
            choice = input(f"{C.bold}Elegí una opción:{C.reset} ").strip().lower()
        except (KeyboardInterrupt, EOFError):
            print("\nChau!")
            return 0

        if choice in ("q", "exit", "salir"):
            print("Chau!")
            return 0

        action = actions.get(choice)
        if action is None:
            print(f"{C.red}Opción inválida: '{choice}'{C.reset}")
            continue

        try:
            action()
            input(f"\n{C.dim}Presioná Enter para volver al menú...{C.reset}")
        except (KeyboardInterrupt, EOFError):
            print(f"\n{C.dim}(operación cancelada){C.reset}")


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))

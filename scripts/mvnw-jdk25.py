#!/usr/bin/env python3
"""Cross-platform Maven Wrapper runner that pins JAVA_HOME to JDK 25 from toolchains.xml."""

import os
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path


def find_toolchain_jdk25() -> Path | None:
    toolchains = Path.home() / ".m2" / "toolchains.xml"
    if not toolchains.is_file():
        return None
    try:
        root = ET.parse(toolchains).getroot()
    except ET.ParseError:
        return None

    for tc in root.findall("toolchain"):
        version = tc.findtext("provides/version", default="").strip()
        jdk_home = tc.findtext("configuration/jdkHome", default="").strip()
        if version == "25" and jdk_home:
            candidate = Path(jdk_home)
            java_bin = candidate / "bin" / ("java.exe" if os.name == "nt" else "java")
            if java_bin.is_file():
                return candidate
    return None


def main() -> int:
    env = os.environ.copy()
    jdk25 = find_toolchain_jdk25()
    if jdk25 is not None:
        env["JAVA_HOME"] = str(jdk25)
        env["PATH"] = str(jdk25 / "bin") + os.pathsep + env.get("PATH", "")

    repo_root = Path(__file__).resolve().parent.parent
    wrapper = repo_root / ("mvnw.cmd" if os.name == "nt" else "mvnw")
    cmd = [str(wrapper), *sys.argv[1:]]
    return subprocess.call(cmd, env=env)


if __name__ == "__main__":
    raise SystemExit(main())

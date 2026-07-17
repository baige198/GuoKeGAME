#!/usr/bin/env python3
"""Fail when the Git index contains private or generated workspace material."""

from __future__ import annotations

import subprocess
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
MAX_FILE_SIZE = 25 * 1024 * 1024
REQUIRED_FILES = {
    "README.md",
    "LICENSE",
    "SECURITY.md",
    "CONTRIBUTING.md",
    "docs/ARCHITECTURE.md",
    "docs/DEPLOYMENT.md",
    "docs/ROADMAP.md",
    "01_backend_admin_h5/backend/RuoYi/ruoyi-admin/src/main/resources/application-druid.example.yml",
    "02_app_hbuilder/GuoKeGAME/.env.example",
}
FORBIDDEN_PARTS = {
    ".m2",
    ".playwright-cli",
    ".tools",
    ".work",
    "03_docs_backup",
    "certs",
    "dist",
    "node_modules",
    "run-output",
    "storage",
    "target",
    "unpackage",
}
FORBIDDEN_SUFFIXES = {
    ".aab",
    ".apk",
    ".exe",
    ".jar",
    ".jks",
    ".key",
    ".keystore",
    ".log",
    ".p12",
    ".pem",
    ".pfx",
    ".pid",
    ".zip",
}
FORBIDDEN_NAMES = {
    ".env.local",
    "application-druid.yml",
    "settings-local.xml",
}
SECRET_MARKERS = {
    "RuoYiLocal!" + "20260417",
    "192.168." + "0.45",
    "154.219." + "117.214",
    "-----BEGIN " + "PRIVATE KEY-----",
    "-----BEGIN RSA " + "PRIVATE KEY-----",
}


def tracked_files() -> list[str]:
    result = subprocess.run(
        ["git", "ls-files"],
        cwd=ROOT,
        check=True,
        capture_output=True,
        text=True,
        encoding="utf-8",
    )
    return [line.strip() for line in result.stdout.splitlines() if line.strip()]


def is_text_candidate(path: Path) -> bool:
    return path.suffix.lower() in {
        "",
        ".bat",
        ".cmd",
        ".cs",
        ".css",
        ".html",
        ".http",
        ".java",
        ".js",
        ".json",
        ".md",
        ".properties",
        ".ps1",
        ".py",
        ".scss",
        ".sh",
        ".sql",
        ".svg",
        ".ts",
        ".txt",
        ".vm",
        ".vue",
        ".xml",
        ".yml",
        ".yaml",
    }


def main() -> int:
    errors: list[str] = []
    files = tracked_files()
    tracked = set(files)

    for required in sorted(REQUIRED_FILES):
        if required not in tracked:
            errors.append(f"missing required public file: {required}")

    for relative in files:
        path = ROOT / relative
        parts = set(Path(relative).parts)
        suffix = path.suffix.lower()

        if parts & FORBIDDEN_PARTS:
            errors.append(f"forbidden directory is tracked: {relative}")
        if suffix in FORBIDDEN_SUFFIXES:
            errors.append(f"forbidden file type is tracked: {relative}")
        if path.name in FORBIDDEN_NAMES:
            errors.append(f"private config is tracked: {relative}")
        if path.exists() and path.stat().st_size > MAX_FILE_SIZE:
            errors.append(f"file exceeds 25 MB: {relative}")

        if not path.exists() or not is_text_candidate(path) or path.stat().st_size > 2 * 1024 * 1024:
            continue

        try:
            content = path.read_text(encoding="utf-8", errors="ignore")
        except OSError as error:
            errors.append(f"cannot read {relative}: {error}")
            continue

        for marker in SECRET_MARKERS:
            if marker in content:
                errors.append(f"sensitive marker found in {relative}: {marker}")

    if errors:
        print("Public repository verification failed:", file=sys.stderr)
        for error in errors:
            print(f"- {error}", file=sys.stderr)
        return 1

    print(f"Public repository verification passed for {len(files)} tracked files.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

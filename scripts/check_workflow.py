#!/usr/bin/env python3
"""Sanity-check the release workflow: required steps exist and run in order.

Deliberately dependency-free (no PyYAML) so it runs anywhere.
"""
import sys

PATH = ".github/workflows/build-apk.yml"

REQUIRED = [
    "Set up Go",
    "Rebuild tunnel AAR with 16 KB page alignment",
    "Build signed release APK",
    "Verify APK package",
]

with open(PATH, encoding="utf-8") as handle:
    text = handle.read()

lines = text.splitlines()
positions = {}
for idx, line in enumerate(lines):
    stripped = line.strip()
    if stripped.startswith("- name:"):
        name = stripped[len("- name:"):].strip()
        positions.setdefault(name, idx)

missing = [name for name in REQUIRED if name not in positions]
if missing:
    print("MISSING STEPS:", missing)
    sys.exit(1)

order = [positions[name] for name in REQUIRED]
if order != sorted(order):
    print("STEPS OUT OF ORDER:", list(zip(REQUIRED, order)))
    sys.exit(1)

# The APK gate must actually be fatal for ELF alignment.
if "inspect_elf_alignment.py" not in text:
    print("MISSING: ELF alignment gate in the verify step")
    sys.exit(1)

print("Workflow OK")
for name in REQUIRED:
    print(f"  line {positions[name] + 1}: {name}")
print("  ELF alignment gate present")

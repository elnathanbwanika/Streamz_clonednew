#!/usr/bin/env python3
"""Report ELF PT_LOAD alignment for every .so inside an AAR or APK.

Android 15+ devices with 16 KB memory pages refuse to install packages whose
native libraries are only 4 KB aligned. This script prints the alignment so CI
(or a developer) can tell whether a bundled .so is the cause of an install
failure such as "There was a problem parsing the package".

Usage: python3 scripts/inspect_elf_alignment.py app/libs/linktunnel.aar
"""
import struct
import sys
import zipfile


def load_alignments(data: bytes):
    """Return (bitness, [PT_LOAD alignments]) for an ELF image."""
    if data[:4] != b"\x7fELF":
        return None, []
    is_64 = data[4] == 2
    little = data[5] == 1
    end = "<" if little else ">"

    if is_64:
        phoff = struct.unpack_from(end + "Q", data, 32)[0]
        phentsize, phnum = struct.unpack_from(end + "HH", data, 54)
        load_type, align_off = 1, 48
        align_fmt = end + "Q"
    else:
        phoff = struct.unpack_from(end + "I", data, 28)[0]
        phentsize, phnum = struct.unpack_from(end + "HH", data, 42)
        load_type, align_off = 1, 28
        align_fmt = end + "I"

    aligns = []
    for i in range(phnum):
        off = phoff + i * phentsize
        if struct.unpack_from(end + "I", data, off)[0] == load_type:
            aligns.append(struct.unpack_from(align_fmt, data, off + align_off)[0])
    return (64 if is_64 else 32), aligns


def main(path: str) -> int:
    bad = 0
    with zipfile.ZipFile(path) as archive:
        names = [n for n in archive.namelist() if n.endswith(".so")]
        if not names:
            print(f"{path}: no .so files")
            return 0
        for name in names:
            bits, aligns = load_alignments(archive.read(name))
            if bits is None:
                print(f"{name}: not an ELF file")
                bad += 1
                continue
            smallest = min(aligns) if aligns else 0
            ok = smallest >= 16384
            print(
                f"{name}: ELF{bits} PT_LOAD alignments="
                f"{[hex(a) for a in aligns]} -> "
                f"{'16 KB OK' if ok else '4 KB ONLY (breaks 16 KB-page devices)'}"
            )
            if not ok:
                bad += 1
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "app/libs/linktunnel.aar"))

#!/usr/bin/env python3
"""Dump PT_LOAD program headers (offset, vaddr, filesz, align) for .so in an AAR/APK."""
import struct
import sys
import zipfile


def dump(name, data):
    if data[:4] != b"\x7fELF":
        print(f"{name}: not ELF")
        return
    is_64 = data[4] == 2
    end = "<" if data[5] == 1 else ">"
    if is_64:
        phoff = struct.unpack_from(end + "Q", data, 32)[0]
        phentsize, phnum = struct.unpack_from(end + "HH", data, 54)
    else:
        phoff = struct.unpack_from(end + "I", data, 28)[0]
        phentsize, phnum = struct.unpack_from(end + "HH", data, 42)
    print(f"\n{name}  (ELF{'64' if is_64 else '32'}, {phnum} phdrs)")
    print(f"{'type':>10} {'offset':>10} {'vaddr':>12} {'filesz':>10} {'align':>8}")
    for i in range(phnum):
        off = phoff + i * phentsize
        ptype = struct.unpack_from(end + "I", data, off)[0]
        if is_64:
            p_offset, p_vaddr, _paddr, p_filesz = struct.unpack_from(end + "QQQQ", data, off + 8)
            p_align = struct.unpack_from(end + "Q", data, off + 48)[0]
        else:
            p_offset, p_vaddr, _paddr, p_filesz = struct.unpack_from(end + "IIII", data, off + 4)
            p_align = struct.unpack_from(end + "I", data, off + 28)[0]
        if ptype == 1:  # PT_LOAD
            congruent = (p_offset % 0x4000) == (p_vaddr % 0x4000)
            print(
                f"{'PT_LOAD':>10} {hex(p_offset):>10} {hex(p_vaddr):>12} "
                f"{hex(p_filesz):>10} {hex(p_align):>8}  "
                f"{'offset/vaddr congruent mod 16K' if congruent else 'NOT congruent mod 16K'}"
            )


def main(path):
    with zipfile.ZipFile(path) as z:
        for n in z.namelist():
            if n.endswith(".so"):
                dump(n, z.read(n))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "app/libs/linktunnel.aar")

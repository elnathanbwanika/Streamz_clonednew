#!/usr/bin/env bash
# Rebuild the userspace WireGuard AAR (wireguard-go + gvisor netstack).
#
# Requirements:
#   - Go 1.26+ with gomobile/gobind installed:
#       go install golang.org/x/mobile/cmd/gomobile@latest
#       go install golang.org/x/mobile/cmd/gobind@latest
#   - Android NDK r27 or newer (16 KB page support). Point ANDROID_NDK_HOME at it.
#   - Android SDK, if ANDROID_HOME is not already set.
#
# Usage:
#   ANDROID_NDK_HOME=/path/to/android-ndk ./scripts/build-tunnel-aar.sh
#
# ── 16 KB page size (important) ───────────────────────────────────────────────
# Android 15+ devices with 16 KB memory pages REFUSE to install an APK whose
# native libraries are only 4 KB aligned. The installer reports the generic
# "There was a problem parsing the package", which looks like a corrupt
# download but is really an ELF alignment problem.
#
# The .so produced by an older NDK has PT_LOAD p_align = 0x1000 and the segment
# offsets are NOT congruent modulo 0x4000, so the alignment cannot be patched
# afterwards — the library has to be re-linked. Hence the linker flags below.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$ROOT/app/libs/linktunnel.aar"

if ! command -v gomobile >/dev/null 2>&1; then
  PATH="$PATH:$(go env GOPATH)/bin"
fi
if ! command -v gomobile >/dev/null 2>&1; then
  echo "gomobile not found (go install golang.org/x/mobile/cmd/gomobile@latest)" >&2
  exit 1
fi
if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  echo "ANDROID_NDK_HOME must point at an Android NDK" >&2
  exit 1
fi
if [[ -z "${ANDROID_HOME:-}" ]]; then
  echo "ANDROID_HOME must point at an Android SDK" >&2
  exit 1
fi

# Force 16 KB page alignment in the external (NDK) linker. NDK r27+ already
# defaults to this, but passing it explicitly keeps older toolchains honest.
PAGE_FLAGS="-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384"
export CGO_LDFLAGS="${CGO_LDFLAGS:-} $PAGE_FLAGS"
export GOFLAGS="${GOFLAGS:-}"

cd "$ROOT/vpnlib"
go mod tidy
mkdir -p "$ROOT/app/libs"
gomobile bind \
  -target=android/arm64,android/arm \
  -androidapi 24 \
  -o "$OUT" \
  .
# gomobile also emits a sources jar next to the AAR; it is not needed in the app.
rm -f "${OUT%.aar}-sources.jar"

# Fail loudly instead of shipping an APK that cannot install on modern devices.
python3 "$ROOT/scripts/inspect_elf_alignment.py" "$OUT"
echo "built $OUT"

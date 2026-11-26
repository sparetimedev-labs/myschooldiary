#!/usr/bin/env bash
set -e

AVD_NAME="${AVD_NAME:-ci_avd}"
TIMEOUT_SECONDS="${EMULATOR_BOOT_TIMEOUT:-120}"

if ! avdmanager list avd | grep -q "$AVD_NAME"; then
    echo "==> Creazione AVD $AVD_NAME..."
    echo "no" | avdmanager create avd -n "$AVD_NAME" -k "system-images;android-34;aosp_atd;x86_64" --force
fi

echo "==> Avvio dell'emulatore Android ($AVD_NAME) in modalità headless..."
emulator -avd "$AVD_NAME" \
    -no-window \
    -no-audio \
    -no-boot-anim \
    -gpu swiftshader_indirect \
    -no-snapshot \
    -no-metrics \
    &
EMU_PID=$!

cleanup() {
    echo "==> Arresto dell'emulatore..."
    adb emu kill 2>/dev/null || kill -9 "$EMU_PID" 2>/dev/null || true
}

echo "==> Attesa connessione ADB..."
ELAPSED=0
while [ "$ELAPSED" -lt "$TIMEOUT_SECONDS" ]; do
    if ! kill -0 "$EMU_PID" 2>/dev/null; then
        echo "ERRORE: Il processo dell'emulatore è terminato prematuramente." >&2
        exit 1
    fi
    if adb get-state 2>/dev/null | grep -qE "^(device|offline)$"; then
        break
    fi
    sleep 2
    ELAPSED=$((ELAPSED + 2))
done

if [ "$ELAPSED" -ge "$TIMEOUT_SECONDS" ]; then
    echo "ERRORE: Timeout in attesa della connessione ADB." >&2
    cleanup
    exit 1
fi

echo "==> Attesa completamento del boot (sys.boot_completed=1)..."
while [ "$ELAPSED" -lt "$TIMEOUT_SECONDS" ]; do
    if ! kill -0 "$EMU_PID" 2>/dev/null; then
        echo "ERRORE: Il processo dell'emulatore è terminato durante il boot." >&2
        exit 1
    fi
    BOOT=$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')
    if [ "$BOOT" = "1" ]; then
        echo "==> Emulatore pronto e avviato con successo! ($ELAPSED secondi)"
        break
    fi
    sleep 2
    ELAPSED=$((ELAPSED + 2))
done

if [ "$ELAPSED" -ge "$TIMEOUT_SECONDS" ]; then
    echo "ERRORE: Timeout raggiunto durante l'avvio dell'emulatore." >&2
    cleanup
    exit 1
fi

adb devices -l

if [ $# -gt 0 ]; then
    trap cleanup EXIT
    echo "==> Esecuzione comando: $*"
    "$@"
fi

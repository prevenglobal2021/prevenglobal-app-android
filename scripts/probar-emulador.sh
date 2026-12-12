#!/bin/bash
# Instala la app en el emulador, la abre y guarda capturas para revisar.
set -x
NIVEL="$1"
SALIDA="capturas-android-$NIVEL"
mkdir -p "$SALIDA"
adb wait-for-device
adb shell getprop ro.build.version.release > "$SALIDA/android.txt"
adb shell dumpsys webviewupdate > "$SALIDA/navegador-interno.txt" 2>&1 || true
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb shell monkey -p com.prevenglobal.app -c android.intent.category.LAUNCHER 1
sleep 25
adb exec-out screencap -p > "$SALIDA/1-al-abrir.png"
sleep 20
adb exec-out screencap -p > "$SALIDA/2-despues.png"
adb shell pidof com.prevenglobal.app > "$SALIDA/proceso-vivo.txt" || echo "LA APP SE CERRO" > "$SALIDA/proceso-vivo.txt"
adb logcat -d > "$SALIDA/logcat.txt"
grep -E "FATAL|AndroidRuntime|Capacitor|chromium" "$SALIDA/logcat.txt" | tail -80 > "$SALIDA/resumen-log.txt" || true
exit 0

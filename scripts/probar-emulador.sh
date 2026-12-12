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
adb shell uiautomator dump /sdcard/pantalla.xml >/dev/null 2>&1; adb shell cat /sdcard/pantalla.xml > "$SALIDA/pantalla.xml" 2>/dev/null || true
adb logcat -d > "$SALIDA/logcat.txt"
# Resumen en texto (aparece como nota del run en GitHub)
WV=$(grep -m1 -iE "Current WebView package" "$SALIDA/navegador-interno.txt" | tr -d '\r')
VIVA=$(cat "$SALIDA/proceso-vivo.txt" | tr -d '\r')
AVISO=$(grep -o 'Hay que actualizar el celular' "$SALIDA/pantalla.xml" | head -1)
TEXTOS=$(grep -o 'text="[^"]\+"' "$SALIDA/pantalla.xml" | head -12 | tr '\n' ' ')
CAIDAS=$(grep -c "FATAL EXCEPTION" "$SALIDA/logcat.txt")
LINEAS=$(grep -iE "Fatal signal|ANR in|prevenglobal.*(died|Died|crash|kill)|Force stopping com.prevenglobal|Killing .*prevenglobal|renderer|Capacitor.*(Loading|error|Error)|AndroidRuntime|SplashScreen|has died|onRenderProcessGone|am_proc_died|wm_on_destroy" "$SALIDA/logcat.txt" | grep -v "^--" | tail -14 | cut -c1-220 | tr '\n' '~' | tr -d '\r')
echo "::notice title=Log Android $NIVEL::$LINEAS"
echo "::notice title=Android $NIVEL::WebView: $WV | proceso: $VIVA | aviso: ${AVISO:-no} | caidas: $CAIDAS | pantalla: $TEXTOS"
grep -E "FATAL|AndroidRuntime|Capacitor|chromium" "$SALIDA/logcat.txt" | tail -80 > "$SALIDA/resumen-log.txt" || true
exit 0

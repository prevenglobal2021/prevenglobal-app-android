package com.prevenglobal.app;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebSettings;
import android.widget.Toast;
import com.getcapacitor.BridgeActivity;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
  Revisión al abrir la app (celulares viejos y celulares sin Google, como
  muchos Honor).

  La app muestra la plataforma con el "navegador interno" del celular
  (Android System WebView). Si ese navegador es muy viejo, la plataforma no
  arranca y antes la persona solo veía "Sin conexión" o una pantalla quieta.
  Ahora:
   - Si el navegador interno es viejo: sale un aviso claro con dos salidas,
     "Abrir en el navegador" (la plataforma funciona igual en Chrome o en el
     navegador del celular) y "Actualizar".
   - Si el navegador interno sí sirve pero Capacitor no lo reconoce (pasa con
     marcas que le ponen otro número a su navegador interno), se abre la
     plataforma normal en vez de la pantalla "Sin conexión".
*/
public class MainActivity extends BridgeActivity {

    // La plataforma usa funciones de JavaScript que llegaron en Chrome 80
    // (febrero de 2020). Con un navegador interno más viejo no arranca.
    private static final int VERSION_MINIMA = 80;
    private static final String URL_PLATAFORMA = "https://prevenglobal.com";
    private static final String PAQUETE_WEBVIEW = "com.google.android.webview";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            revisarNavegadorInterno();
        } catch (Throwable error) {
            // La revisión nunca debe impedir que la app abra.
        }
    }

    private void revisarNavegadorInterno() {
        if (bridge == null) {
            // El celular no tiene navegador interno activo.
            mostrarAviso(0);
            return;
        }
        int version = versionNavegadorInterno();
        if (version <= 0) return; // No se pudo saber: se deja abrir normal.

        if (version < VERSION_MINIMA) {
            mostrarAviso(version);
            return;
        }

        // Navegador interno moderno, pero Capacitor lo dio por viejo (por el
        // nombre o número del paquete) y cargó "Sin conexión": abrir la plataforma.
        boolean capacitorLoAcepta = true;
        try {
            capacitorLoAcepta = bridge.isMinimumWebViewInstalled();
        } catch (Throwable ignorar) {
            capacitorLoAcepta = false;
        }
        if (!capacitorLoAcepta && bridge.getWebView() != null) {
            String url = bridge.getAppUrl();
            bridge.getWebView().loadUrl(url != null ? url : URL_PLATAFORMA);
        }
    }

    /** Versión principal del navegador interno, leída de su "Chrome/NN". 0 si no se sabe. */
    private int versionNavegadorInterno() {
        try {
            String agente = WebSettings.getDefaultUserAgent(this);
            Matcher m = Pattern.compile("Chrome/(\\d+)").matcher(agente);
            if (m.find()) return Integer.parseInt(m.group(1));
        } catch (Throwable ignorar) {
            // Sin dato.
        }
        return 0;
    }

    private void mostrarAviso(int version) {
        String mensaje;
        if (version > 0) {
            mensaje = "Este celular tiene el navegador interno desactualizado (versión " + version
                + "). La app necesita la versión " + VERSION_MINIMA + " o más nueva.\n\n"
                + "Puedes usar la plataforma ya mismo en el navegador del celular, o actualizar "
                + "\"Android System WebView\" desde la tienda de apps y volver a abrir la app.";
        } else {
            mensaje = "Este celular no tiene activo el navegador interno que la app necesita "
                + "(\"Android System WebView\").\n\n"
                + "Puedes usar la plataforma ya mismo en el navegador del celular, o activar o "
                + "instalar \"Android System WebView\" y volver a abrir la app.";
        }
        AlertDialog aviso = new AlertDialog.Builder(this)
            .setTitle("Hay que actualizar el celular")
            .setMessage(mensaje)
            .setCancelable(false)
            .setPositiveButton("Abrir en el navegador", null)
            .setNeutralButton("Actualizar", null)
            .setNegativeButton("Seguir igual", (d, w) -> d.dismiss())
            .create();
        aviso.setOnShowListener(d -> {
            // Los dos botones dejan el aviso abierto: si la persona vuelve a la
            // app sin haber actualizado, sigue viendo qué hacer.
            aviso.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> abrirEnNavegador());
            aviso.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> abrirTienda());
        });
        aviso.show();
    }

    private void abrirEnNavegador() {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(URL_PLATAFORMA));
            i.addCategory(Intent.CATEGORY_BROWSABLE);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No hay un navegador instalado. Abre prevenglobal.com desde cualquier navegador.", Toast.LENGTH_LONG).show();
        }
    }

    private void abrirTienda() {
        // market:// lo abre Play Store y también tiendas de otras marcas
        // (AppGallery de Huawei, tienda de Honor) cuando el celular no tiene Google.
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + PAQUETE_WEBVIEW));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Este celular no tiene tienda de apps. Usa \"Abrir en el navegador\".", Toast.LENGTH_LONG).show();
        }
    }
}

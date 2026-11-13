package com.donatrack.integracion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Lee la configuración de los tests E2E. Todo valor sale de una variable de entorno; nada queda escrito en el código
 * salvo el valor por defecto para desarrollo local.
 * <ul>
 *   <li>{@link #get}: variable del proceso → {@code .env} de la raíz del repo → valor por defecto. Para secretos y
 *       credenciales que ya están en el {@code .env} que usa docker compose (INTERNAL_API_TOKEN, etc.).</li>
 *   <li>{@link #url}: variable del proceso → valor por defecto. No mira el {@code .env}: ahí las URLs son hostnames
 *       internos de Docker (servicio-donaciones, broker…) y desde la máquina del que corre los tests no resuelven.</li>
 * </ul>
 */
final class Entorno {

    private static final Map<String, String> DOT_ENV = cargarDotEnv();

    private Entorno() {
    }

    static String get(String nombre, String defecto) {
        String delProceso = System.getenv(nombre);
        if (delProceso != null && !delProceso.isBlank()) {
            return delProceso;
        }
        String delArchivo = DOT_ENV.get(nombre);
        return delArchivo != null && !delArchivo.isBlank() ? delArchivo : defecto;
    }

    static String url(String nombre, String defecto) {
        String valor = System.getenv(nombre);
        return valor != null && !valor.isBlank() ? valor : defecto;
    }

    /** Busca el .env en la carpeta actual y hacia arriba (los tests corren desde tests-integracion/). */
    private static Map<String, String> cargarDotEnv() {
        Map<String, String> valores = new HashMap<>();
        Path carpeta = Path.of("").toAbsolutePath();
        for (; carpeta != null; carpeta = carpeta.getParent()) {
            Path archivo = carpeta.resolve(".env");
            if (!Files.isRegularFile(archivo)) {
                continue;
            }
            try {
                for (String linea : Files.readAllLines(archivo)) {
                    String limpia = linea.strip();
                    int igual = limpia.indexOf('=');
                    if (limpia.isEmpty() || limpia.startsWith("#") || igual <= 0) {
                        continue;
                    }
                    String valor = limpia.substring(igual + 1).strip();
                    if (valor.length() >= 2 && (valor.startsWith("\"") && valor.endsWith("\"")
                            || valor.startsWith("'") && valor.endsWith("'"))) {
                        valor = valor.substring(1, valor.length() - 1);
                    }
                    valores.put(limpia.substring(0, igual).strip(), valor);
                }
            } catch (IOException e) {
                // Sin .env legible se usan las variables del proceso y los valores por defecto.
            }
            break;
        }
        return valores;
    }
}

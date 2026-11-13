package com.donatrack.integracion;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Token para cada pedido de los tests E2E. Los tests actúan como la persona administradora (login contra
 * servicio-autenticacion) salvo en los endpoints que solo puede llamar otro servicio, donde usan el token interno:
 * logística completa, el alta directa de donantes/entidades en donaciones y la confirmación de entregas en el broker.
 */
final class Credenciales {

    private static final String AUTENTICACION =
        System.getenv().getOrDefault("AUTENTICACION_URL", "http://localhost:8086/api");
    private static final String TOKEN_INTERNO =
        System.getenv().getOrDefault("INTERNAL_API_TOKEN", "donatrack-token-interno-dev");
    private static final String ADMIN_EMAIL = System.getenv().getOrDefault("ADMIN_EMAIL", "admin@donatrack.com");
    private static final String ADMIN_CONTRASENA = System.getenv().getOrDefault("ADMIN_CONTRASENA", "admin123");

    private static final Pattern SOLO_SERVICIO = Pattern.compile(
        "^POST .*/api/(donantes|entidades)$"
            + "|^POST .*/entregas/[^/]+/(recibida|no-recibida)$");

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();

    private static String tokenAdmin;
    private static Instant venceAdmin = Instant.EPOCH;

    private Credenciales() {
    }

    static String para(String metodo, String url, String urlLogistica) throws Exception {
        String sinQuery = url.contains("?") ? url.substring(0, url.indexOf('?')) : url;
        if (url.startsWith(urlLogistica) || SOLO_SERVICIO.matcher(metodo + " " + sinQuery).matches()) {
            return TOKEN_INTERNO;
        }
        return admin();
    }

    static String para(String metodo, String url) throws Exception {
        return para(metodo, url, "\u0000");
    }

    /** Token de la persona administradora; se pide de nuevo antes de que venza (dura 5 minutos). */
    static synchronized String admin() throws Exception {
        if (tokenAdmin != null && Instant.now().isBefore(venceAdmin)) {
            return tokenAdmin;
        }
        String cuerpo = JSON.writeValueAsString(java.util.Map.of("email", ADMIN_EMAIL, "contrasena", ADMIN_CONTRASENA));
        HttpResponse<String> respuesta = HTTP.send(HttpRequest.newBuilder(URI.create(AUTENTICACION + "/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo))
                .build(), HttpResponse.BodyHandlers.ofString());
        if (respuesta.statusCode() != 200) {
            throw new IllegalStateException("No se pudo iniciar sesión como admin: " + respuesta.statusCode() + " " + respuesta.body());
        }
        JsonNode sesion = JSON.readTree(respuesta.body());
        tokenAdmin = sesion.get("accessToken").asText();
        venceAdmin = Instant.now().plusSeconds(Math.max(30, sesion.get("expiraEn").asLong() - 60));
        return tokenAdmin;
    }
}

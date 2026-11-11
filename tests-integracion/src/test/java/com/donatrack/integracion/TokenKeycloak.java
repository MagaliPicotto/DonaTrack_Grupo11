package com.donatrack.integracion;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Access token del client {@code tests-integracion} (client credentials, rol ADMIN) para llamar a donaciones
 * e incentivos. Se reusa hasta poco antes de que venza.
 */
final class TokenKeycloak {

    private static final String URL_TOKEN = System.getenv().getOrDefault("KEYCLOAK_URL", "http://localhost:8180")
            + "/realms/donatrack/protocol/openid-connect/token";
    private static final String CLIENT_ID = System.getenv().getOrDefault("KC_CLIENT_ID_TESTS_INTEGRACION", "tests-integracion");
    private static final String CLIENT_SECRET = System.getenv().getOrDefault("KC_SECRET_TESTS_INTEGRACION", "tests-integracion-secret-dev");

    private static String token;
    private static Instant vence = Instant.MIN;

    private TokenKeycloak() {
    }

    static synchronized String obtener() throws Exception {
        if (token == null || Instant.now().isAfter(vence)) {
            String formulario = "grant_type=client_credentials"
                    + "&client_id=" + URLEncoder.encode(CLIENT_ID, StandardCharsets.UTF_8)
                    + "&client_secret=" + URLEncoder.encode(CLIENT_SECRET, StandardCharsets.UTF_8);
            HttpRequest pedido = HttpRequest.newBuilder(URI.create(URL_TOKEN))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(formulario))
                    .build();
            HttpResponse<String> respuesta = HttpClient.newHttpClient().send(pedido, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() != 200) {
                throw new IllegalStateException("Keycloak no dio el token (" + respuesta.statusCode() + "): " + respuesta.body());
            }
            JsonNode cuerpo = new ObjectMapper().readTree(respuesta.body());
            token = cuerpo.get("access_token").asText();
            vence = Instant.now().plusSeconds(cuerpo.get("expires_in").asLong() - 30);
        }
        return token;
    }
}

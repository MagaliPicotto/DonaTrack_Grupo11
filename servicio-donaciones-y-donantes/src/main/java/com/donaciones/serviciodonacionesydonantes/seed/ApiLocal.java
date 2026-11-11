package com.donaciones.serviciodonacionesydonantes.seed;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Llama a la API de este mismo servicio. El seed carga los datos de ejemplo por acá para pasar por
 * la misma lógica que usan Swagger y el front, y Swagger busca por acá los ids de esos datos.
 * Usa el token propio del servicio (rol SERVICIO), igual que cualquier otro cliente de la API.
 */
@Component
public class ApiLocal {

    private final RestClient restClient;

    public ApiLocal(
        RestClient.Builder restClientBuilder,
        @Value("${server.port}") int puerto,
        @Value("${spring.mvc.servlet.path:}") String servletPath,
        OAuth2ClientHttpRequestInterceptor tokenDeServicio
    ) {
        this.restClient = restClientBuilder.clone()
            .baseUrl("http://localhost:" + puerto + servletPath)
            .requestInterceptor(tokenDeServicio)
            .build();
    }

    public JsonNode post(String uri, String cuerpo, Object... variables) {
        return restClient.post()
            .uri(uri, variables)
            .contentType(MediaType.APPLICATION_JSON)
            .body(cuerpo)
            .retrieve()
            .body(JsonNode.class);
    }

    public JsonNode get(String uri, Object... variables) {
        return restClient.get().uri(uri, variables).retrieve().body(JsonNode.class);
    }

    /** Id del donante cuyo documento es {@code documento}, si existe. */
    public Optional<UUID> idDonante(String documento) {
        return idEn(get("/donantes"), d -> documento.equals(d.path("persona").path("documento").path("detalle").asText()));
    }

    /** Id de la entidad beneficiaria cuyo CUIT es {@code cuit}, si existe. */
    public Optional<UUID> idEntidad(String cuit) {
        return idEn(get("/entidades"), e -> cuit.equals(e.path("personaJuridica").path("documento").path("detalle").asText()));
    }

    /** Id de la primera necesidad de la entidad con ese tipo y subcategoría. */
    public Optional<UUID> idNecesidad(UUID idEntidad, String tipo, String subcategoria) {
        return idEn(get("/entidades/{id}/necesidades", idEntidad),
            n -> tipo.equals(n.path("tipo").asText()) && subcategoria.equals(n.path("subcategoria").asText()));
    }

    /** Id de la primera donación independiente del donante con esa subcategoría y estado. */
    public Optional<UUID> idDonacion(UUID idDonante, String subcategoria, String estado) {
        JsonNode donaciones = get("/donantes/{id}/donaciones-independientes", idDonante);
        for (JsonNode d : donaciones) {
            if (subcategoria.equals(d.path("subcategoria").asText()) && estado.equals(d.path("estado").asText())) {
                return Optional.of(UUID.fromString(d.path("idDonacion").asText()));
            }
        }
        return Optional.empty();
    }

    /** Necesidad de la primera asignación posible de la donación (las genera POST /asignaciones/generar-posibles). */
    public Optional<UUID> idPrimeraNecesidadPosible(UUID idDonacion) {
        try {
            JsonNode opciones = get("/asignaciones/posibles/{id}", idDonacion);
            if (opciones != null && opciones.size() > 0) {
                return Optional.of(UUID.fromString(opciones.get(0).path("necesidad").path("id").asText()));
            }
        } catch (HttpClientErrorException.NotFound sinOpciones) {
            // todavía no se generaron
        }
        return Optional.empty();
    }

    private static Optional<UUID> idEn(JsonNode lista, Predicate<JsonNode> condicion) {
        if (lista == null) {
            return Optional.empty();
        }
        for (JsonNode elemento : lista) {
            if (condicion.test(elemento)) {
                return Optional.of(UUID.fromString(elemento.path("id").asText()));
            }
        }
        return Optional.empty();
    }
}

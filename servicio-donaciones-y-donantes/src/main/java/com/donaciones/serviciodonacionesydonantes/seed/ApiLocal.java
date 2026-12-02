package com.donaciones.serviciodonacionesydonantes.seed;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.donaciones.serviciodonacionesydonantes.plugins.InterceptorTokenInterno;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Llama a la API de este mismo servicio. El seed carga los datos de ejemplo por acá para pasar por
 * la misma lógica que usan Swagger y el front, y Swagger busca por acá los ids de esos datos.
 */
@Component
public class ApiLocal {

    private final RestClient restClient;

    public ApiLocal(
        RestClient.Builder restClientBuilder,
        @Value("${server.port}") int puerto,
        @Value("${spring.mvc.servlet.path:}") String servletPath,
        InterceptorTokenInterno tokenInterno
    ) {
        // Entra con el token interno: el seed usa endpoints que solo puede llamar un servicio (alta de donantes, etc.).
        this.restClient = restClientBuilder.clone()
            .baseUrl("http://localhost:" + puerto + servletPath)
            .requestInterceptor(tokenInterno)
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

    /** Registra una donación sin fotos: el endpoint es multipart, con el JSON en la parte "datos". */
    public JsonNode postDonacion(String datos, UUID idDonante) {
        // Sin MultipartBodyBuilder: necesita reactive-streams en el classpath y este servicio no es reactivo.
        HttpHeaders cabecerasDatos = new HttpHeaders();
        cabecerasDatos.setContentType(MediaType.APPLICATION_JSON);
        MultiValueMap<String, Object> cuerpo = new LinkedMultiValueMap<>();
        cuerpo.add("datos", new HttpEntity<>(datos, cabecerasDatos));
        return restClient.post()
            .uri("/donantes/{id}/donaciones", idDonante)
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .body(cuerpo)
            .retrieve()
            .body(JsonNode.class);
    }

    public JsonNode get(String uri, Object... variables) {
        return restClient.get().uri(uri, variables).retrieve().body(JsonNode.class);
    }

    /** Id del donante cuyo documento es {@code documento}, si existe. */
    public Optional<UUID> idDonante(String documento) {
        return idEnPaginas("/donantes", d -> documento.equals(d.path("documento").asText()));
    }

    /** Id de la entidad beneficiaria cuyo CUIT es {@code cuit}, si existe. */
    public Optional<UUID> idEntidad(String cuit) {
        return idEnPaginas("/entidades", e -> cuit.equals(e.path("documento").path("detalle").asText()));
    }

    /** Recorre todas las páginas de un listado paginado hasta encontrar el elemento. */
    private Optional<UUID> idEnPaginas(String uri, Predicate<JsonNode> condicion) {
        int pagina = 0;
        while (true) {
            JsonNode respuesta = get(uri + "?pagina={pagina}&tamanio=100", pagina);
            if (respuesta == null) {
                return Optional.empty();
            }
            Optional<UUID> id = idEn(respuesta.path("contenido"), condicion);
            if (id.isPresent() || pagina + 1 >= respuesta.path("totalPaginas").asInt()) {
                return id;
            }
            pagina++;
        }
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

    /** Si el donante ya tiene alguna donación independiente de esa subcategoría, en cualquier estado. */
    public boolean tieneDonacion(UUID idDonante, String subcategoria) {
        JsonNode donaciones = get("/donantes/{id}/donaciones-independientes", idDonante);
        if (donaciones != null) {
            for (JsonNode d : donaciones) {
                if (subcategoria.equals(d.path("subcategoria").asText())) {
                    return true;
                }
            }
        }
        return false;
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

package com.donaciones.serviciodonacionesydonantes.plugins.broker;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoAutenticadoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Rutas del broker con el token de quien llama (no el interno): el broker verifica con él que el camión sea del
 * chofer y registra quién inició la ruta.
 */
@Service
public class BrokerRutasClient {
    private static final Logger log = LoggerFactory.getLogger(BrokerRutasClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.broker.url}")
    private String url;

    public BrokerRutasClient() {
        this(new RestTemplate());
    }

    BrokerRutasClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    void setUrl(String url) {
        this.url = url;
    }

    /** POST /rutas/iniciar. Los errores del broker (409 ya iniciada, 403 camión ajeno...) se devuelven igual. */
    public void iniciar(String patente, String fecha, String authorization) {
        llamar(HttpMethod.POST, "/rutas/iniciar", patente, fecha, authorization, "iniciar la ruta");
    }

    /** Ids de las donaciones de todas las paradas de la ruta (GET /rutas/detalle). */
    public List<UUID> idsDonaciones(String patente, String fecha, String authorization) {
        String cuerpo = llamar(HttpMethod.GET, "/rutas/detalle", patente, fecha, authorization, "leer la ruta");
        List<UUID> ids = new ArrayList<>();
        if (cuerpo == null || cuerpo.isBlank()) {
            return ids;
        }
        try {
            JsonNode detalle = mapper.readTree(cuerpo);
            detalle.path("paradas").forEach(p -> p.path("idsDonaciones").forEach(id -> ids.add(UUID.fromString(id.asText()))));
        } catch (Exception e) {
            throw new ServicioExternoException("La ruta que devolvió logística no se pudo leer", e);
        }
        return ids;
    }

    private String llamar(HttpMethod metodo, String ruta, String patente, String fecha, String authorization, String operacion) {
        HttpHeaders headers = new HttpHeaders();
        if (authorization != null) {
            headers.set(HttpHeaders.AUTHORIZATION, authorization);
        }
        try {
            return restTemplate.exchange(url + ruta + "?patente={patente}&fecha={fecha}", metodo,
                new HttpEntity<>(headers), String.class, patente, fecha).getBody();
        } catch (RestClientResponseException e) {
            int estado = e.getStatusCode().value();
            log.warn("El broker respondió {} al {} (patente={}, fecha={})", estado, operacion, patente, fecha);
            String detalle = mensaje(e, "No se pudo " + operacion);
            switch (estado) {
                case 400 -> throw new SolicitudInvalidaException(detalle);
                case 401 -> throw new NoAutenticadoException(detalle);
                case 403 -> throw new SinPermisoException(detalle);
                case 404 -> throw new NoEncontradoException(detalle);
                case 409 -> throw new ConflictoException(detalle);
                default -> throw new ServicioExternoException(detalle, e);
            }
        } catch (RestClientException e) {
            log.error("Falló la llamada al broker: operación={}, patente={}", operacion, patente);
            throw new ServicioExternoException("No se pudo " + operacion + " en logística", e);
        }
    }

    /** El "detail" o "message" del error del broker, o el texto por defecto. */
    private String mensaje(RestClientResponseException e, String porDefecto) {
        try {
            JsonNode cuerpo = mapper.readTree(e.getResponseBodyAsString());
            for (String campo : List.of("detail", "message", "mensaje", "error")) {
                if (cuerpo.hasNonNull(campo) && !cuerpo.get(campo).asText().isBlank()) {
                    return cuerpo.get(campo).asText();
                }
            }
        } catch (Exception ignorado) {
            // cuerpo vacío o no JSON
        }
        return porDefecto;
    }
}

package com.broker.broker.donacion.client;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.broker.broker.donacion.dto.DonacionAsignada;
import com.broker.broker.entrega.dto.EntregaRecibida;
import com.broker.broker.entrega.dto.FotosEntrega;

@Service
public class ClienteLogisticaPropia implements ClienteLogistica {

    private static final Logger log = LoggerFactory.getLogger(ClienteLogisticaPropia.class);
    private final RestTemplate restTemplate;
    private final String url;

    public ClienteLogisticaPropia(
            RestTemplate restTemplate,
            @Value("${app.logistica.url}") String url) {
        this.restTemplate = restTemplate;
        this.url = url;
    }

    @Override
    public boolean estaDisponible() {
        try {
            Boolean disponible = restTemplate.getForObject(url + "/disponible", Boolean.class);
            return Boolean.TRUE.equals(disponible);
        } catch (RestClientException e) {
            log.warn("Logística propia no disponible (GET /disponible): {}", e.getClass().getSimpleName());
            return false;
        }
    }

    @Override
    public ResponseEntity<String> enviar(DonacionAsignada donacion) {
        try {
            ResponseEntity<String> respuesta = restTemplate.postForEntity(url + "/donaciones", donacion, String.class);
            log.info("Donación {} enviada a la logística propia. Estado HTTP: {}.",
                    donacion == null ? null : donacion.getId(), respuesta.getStatusCode().value());
            return ResponseEntity.status(respuesta.getStatusCode()).body(respuesta.getBody());
        } catch (HttpStatusCodeException e) {
            registrarFalla("POST", "/donaciones", e.getStatusCode());
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Logística propia sin respuesta. Operación: POST /donaciones. Error: {}.", e.getClass().getSimpleName());
            throw e;
        }
    }

    @Override
    public ResponseEntity<String> confirmarRecepcion(String idEntrega, String foto) {
        return reenviar(HttpMethod.POST, url + "/entrega/" + idEntrega + "/recibida", new EntregaRecibida(foto));
    }

    @Override
    public ResponseEntity<String> marcarNoRecibida(String idEntrega) {
        return reenviar(HttpMethod.POST, url + "/entrega/" + idEntrega + "/no-recibida", null);
    }

    @Override
    public ResponseEntity<String> marcarPendiente(String idEntrega) {
        return reenviar(HttpMethod.POST, url + "/entrega/" + idEntrega + "/pendiente", null);
    }

    @Override
    public ResponseEntity<String> cargarFotos(String idEntrega, List<String> fotos) {
        return reenviar(HttpMethod.POST, url + "/entrega/" + idEntrega + "/fotos", new FotosEntrega(fotos));
    }

    // Los métodos de consulta de abajo existen solo en la logística propia: la extra es un stub sin datos.
    public ResponseEntity<String> listarEntregas(String estado) {
        UriComponentsBuilder destino = UriComponentsBuilder.fromUriString(url + "/entrega");

        if (estado != null) {
            destino.queryParam("estado", estado);
        }

        return reenviar(HttpMethod.GET, destino.toUriString(), null);
    }

    public ResponseEntity<String> obtenerSeguimientos(String idsDonacion) {
        String destino = UriComponentsBuilder.fromUriString(url + "/entrega/seguimiento")
                .queryParam("idsDonacion", idsDonacion)
                .toUriString();
        return reenviar(HttpMethod.GET, destino, null);
    }

    public ResponseEntity<String> obtenerUbicacionCamion(String patente) {
        return reenviar(HttpMethod.GET, url + "/camiones/" + patente + "/ubicacion", null);
    }

    public ResponseEntity<String> obtenerSeguimientoDonacion(String idDonacion) {
        return reenviar(HttpMethod.GET, url + "/donaciones/" + idDonacion + "/seguimiento", null);
    }

    @Override
    public ResponseEntity<String> iniciarRuta(String patente, String fecha) {
        return reenviar(HttpMethod.POST, urlRuta("/ruta/iniciar", patente, fecha), null);
    }

    @Override
    public ResponseEntity<String> obtenerRuta(String patente, String fecha) {
        return reenviar(HttpMethod.GET, urlRuta("/ruta/", patente, fecha), null);
    }

    /** Todas las rutas de una fecha ya armadas (logística: GET /ruta/del-dia). */
    public ResponseEntity<String> obtenerRutasDelDia(String fecha) {
        String destino = org.springframework.web.util.UriComponentsBuilder.fromUriString(url + "/ruta/del-dia")
                .queryParam("fecha", fecha)
                .toUriString();
        return reenviar(HttpMethod.GET, destino, null);
    }

    @Override
    public ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha) {
        return reenviar(HttpMethod.GET, urlRuta("/ruta/siguiente", patente, fecha), null);
    }

    @Override
    public List<UUID> buscarDonacionesListasParaEntrega() {
        try {
            UUID[] ids = restTemplate.getForObject(url + "/donaciones/listas-para-entrega", UUID[].class);
            // Se descartan ids nulos (List.of no los acepta).
            return ids == null ? List.of() : Arrays.stream(ids).filter(Objects::nonNull).toList();
        } catch (RestClientException e) {
            // Si logística no responde no hay donaciones para marcar: el job de donaciones vuelve a consultar en la próxima corrida.
            log.warn("No se pudo consultar las donaciones listas para entrega en logística: {}", e.getMessage());
            return List.of();
        }
    }

    // ABM de camiones (lo usa la persona administradora, R18): se reenvía tal cual a logística.
    public ResponseEntity<String> listarCamiones() {
        return reenviar(HttpMethod.GET, url + "/camiones/", null);
    }

    public ResponseEntity<String> listarCamionesDisponibles() {
        return reenviar(HttpMethod.GET, url + "/camiones/disponible", null);
    }

    public ResponseEntity<String> obtenerCamion(String patente) {
        return reenviar(HttpMethod.GET, url + "/camiones/" + patente, null);
    }

    /** Camiones en los que está habilitado un chofer (logística: GET /camiones/chofer/{idChofer}). */
    public ResponseEntity<String> camionesDeChofer(String idChofer) {
        return reenviar(HttpMethod.GET, url + "/camiones/chofer/" + idChofer, null);
    }

    /** Inicia la ruta registrando qué chofer la arrancó (null si la inicia el admin). */
    public ResponseEntity<String> iniciarRuta(String patente, String fecha, String idChofer) {
        return reenviar(HttpMethod.POST, conChofer(urlRuta("/ruta/iniciar", patente, fecha), idChofer), null);
    }

    /** Próxima parada; si la ruta la inició otro chofer, logística responde 409. */
    public ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha, String idChofer) {
        return reenviar(HttpMethod.GET, conChofer(urlRuta("/ruta/siguiente", patente, fecha), idChofer), null);
    }

    /** Fin del recorrido; logística responde 409 si quedan paradas o la ruta la sigue otro chofer. */
    public ResponseEntity<String> finalizarRuta(String patente, String fecha, String idChofer) {
        return reenviar(HttpMethod.POST, conChofer(urlRuta("/ruta/finalizar", patente, fecha), idChofer), null);
    }

    /** La ruta de un camión ya armada: paradas con dirección y estado, ubicación y quién la inició. */
    public ResponseEntity<String> obtenerDetalleRuta(String patente, String fecha) {
        return reenviar(HttpMethod.GET, urlRuta("/ruta/detalle", patente, fecha), null);
    }

    /** El admin pasa la ruta a otro chofer. */
    public ResponseEntity<String> reasignarChofer(String patente, String fecha, String idChofer) {
        return reenviar(HttpMethod.PATCH, conChofer(urlRuta("/ruta/chofer", patente, fecha), idChofer), null);
    }

    private static String conChofer(String destino, String idChofer) {
        return idChofer == null ? destino
                : org.springframework.web.util.UriComponentsBuilder.fromUriString(destino)
                        .queryParam("idChofer", idChofer).toUriString();
    }

    public ResponseEntity<String> agregarCamion(String camionJson) {
        return reenviar(HttpMethod.POST, url + "/camiones/", json(camionJson));
    }

    public ResponseEntity<String> modificarCamion(String patente, String camionJson) {
        return reenviar(HttpMethod.PATCH, url + "/camiones/" + patente, json(camionJson));
    }

    public ResponseEntity<String> cambiarDisponibilidadCamion(String patente) {
        return reenviar(HttpMethod.PATCH, url + "/camiones/" + patente + "/disponibilidad", null);
    }

    public ResponseEntity<String> eliminarCamion(String patente) {
        return reenviar(HttpMethod.DELETE, url + "/camiones/" + patente, null);
    }

    private static HttpEntity<String> json(String cuerpo) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(cuerpo, headers);
    }

    private String urlRuta(String path, String patente, String fecha) {
        return UriComponentsBuilder.fromUriString(url + path)
                .queryParam("patente", patente)
                .queryParam("fecha", fecha)
                .toUriString();
    }

    // Reenvía el pedido a logística y devuelve su respuesta tal cual (status, Content-Type y body).
    private ResponseEntity<String> reenviar(HttpMethod metodo, String destino, Object cuerpo) {
        try {
            HttpEntity<?> entidad = cuerpo == null ? null
                    : cuerpo instanceof HttpEntity<?> conHeaders ? conHeaders : new HttpEntity<>(cuerpo);
            ResponseEntity<String> respuesta = restTemplate.exchange(destino, metodo, entidad, String.class);
            return construirRespuesta(respuesta.getStatusCode(), respuesta.getHeaders(), respuesta.getBody());
        } catch (HttpStatusCodeException e) {
            registrarFalla(metodo.name(), operacion(destino), e.getStatusCode());
            return construirRespuesta(e.getStatusCode(), e.getResponseHeaders(), e.getResponseBodyAsString());
        } catch (RestClientException e) {
            log.error("Logística propia sin respuesta. Operación: {} {}. Error: {}.",
                    metodo.name(), operacion(destino), e.getClass().getSimpleName());
            throw e;
        }
    }

    // 5xx: falla de logística (ERROR). 4xx: rechazo de negocio o recurso inexistente (WARN; el 404 dispara el respaldo).
    private void registrarFalla(String metodo, String operacion, HttpStatusCode estado) {
        if (estado.is5xxServerError()) {
            log.error("Logística propia falló. Operación: {} {}. Estado HTTP: {}.", metodo, operacion, estado.value());
        } else {
            log.warn("Logística propia rechazó el pedido. Operación: {} {}. Estado HTTP: {}.", metodo, operacion, estado.value());
        }
    }

    // El destino sin el host: solo path y query (patente, fecha, ids).
    private String operacion(String destino) {
        return destino != null && destino.startsWith(url) ? destino.substring(url.length()) : destino;
    }

    private ResponseEntity<String> construirRespuesta(HttpStatusCode estado, HttpHeaders headers, String cuerpo) {
        ResponseEntity.BodyBuilder respuesta = ResponseEntity.status(estado);

        if (headers != null && headers.getContentType() != null) {
            respuesta.contentType(headers.getContentType());
        }

        return respuesta.body(cuerpo);
    }
}

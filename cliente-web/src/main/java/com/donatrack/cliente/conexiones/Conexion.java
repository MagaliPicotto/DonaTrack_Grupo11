package com.donatrack.cliente.conexiones;

import java.net.URI;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.HashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.donatrack.cliente.conexiones.errores.MensajesError;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.conexiones.errores.AvisosConexion;
import com.donatrack.cliente.seguridad.SesionVencidaException;

/**
 * Base de las conexiones del cliente-web con los servicios. Cada servicio hereda de acá y aporta su URL base.
 *
 * <p>Las vistas (controllers) indican la URL (relativa a la base del servicio), los query params y el body.
 * La URL es una ruta literal: no admite variables {@code {x}} y no se codifica (lo que cambia va en los query
 * params; un id en la ruta lo arma quien llama, ya validado).
 * Si la request sale bien devuelven el cuerpo de la respuesta (null si no tiene).
 */
public abstract class Conexion {

    private static final Logger LOG = LoggerFactory.getLogger(Conexion.class);
    private static final ObjectMapper LECTOR_JSON = new ObjectMapper();
    private static final String RUTA_GRAPHQL = "/graphql";

    private final String servicio;
    private final String urlBase;
    private final FabricaClientes fabrica;
    private final RestClient clienteConTimeout;
    private final RestClient clienteSinTimeout;
    private final boolean sinLimiteDeLectura;
    private final boolean mostrarAviso;

    protected Conexion(String servicio, String urlBase, FabricaClientes fabrica) {
        this(servicio, urlBase, fabrica, fabrica.crear(urlBase, true), fabrica.crear(urlBase, false), false, true);
    }

    private Conexion(String servicio, String urlBase, FabricaClientes fabrica, RestClient clienteConTimeout,
            RestClient clienteSinTimeout, boolean sinLimiteDeLectura, boolean mostrarAviso) {
        this.servicio = servicio;
        this.urlBase = urlBase;
        this.fabrica = fabrica;
        this.clienteConTimeout = clienteConTimeout;
        this.clienteSinTimeout = clienteSinTimeout;
        this.sinLimiteDeLectura = sinLimiteDeLectura;
        this.mostrarAviso = mostrarAviso;
    }

    /** Misma conexión, pero esta request puede tardar lo que haga falta (sin timeout de lectura). */
    public Conexion sinTimeout() {
        return new Vista(this, true, mostrarAviso);
    }

    /** Misma conexión, pero un error no deja aviso automático (el controller lo maneja por su cuenta). */
    public Conexion sinAviso() {
        return new Vista(this, sinLimiteDeLectura, false);
    }

    public <T> T getRequest(String url, Map<String, String> queryParams, Class<T> tipo) {
        return ejecutar(HttpMethod.GET, url, queryParams, null, ParameterizedTypeReference.forType(tipo), MediaType.APPLICATION_JSON);
    }

    public <T> T getRequest(String url, Map<String, String> queryParams, ParameterizedTypeReference<T> tipo) {
        return ejecutar(HttpMethod.GET, url, queryParams, null, tipo, MediaType.APPLICATION_JSON);
    }

    public <T> T postRequest(String url, Map<String, String> queryParams, Object body, Class<T> tipo) {
        return ejecutar(HttpMethod.POST, url, queryParams, body, ParameterizedTypeReference.forType(tipo), MediaType.APPLICATION_JSON);
    }

    public <T> T postRequest(String url, Map<String, String> queryParams, Object body,
            ParameterizedTypeReference<T> tipo) {
        return ejecutar(HttpMethod.POST, url, queryParams, body, tipo, MediaType.APPLICATION_JSON);
    }

    public <T> T putRequest(String url, Map<String, String> queryParams, Object body, Class<T> tipo) {
        return ejecutar(HttpMethod.PUT, url, queryParams, body, ParameterizedTypeReference.forType(tipo), MediaType.APPLICATION_JSON);
    }

    public <T> T putRequest(String url, Map<String, String> queryParams, Object body,
            ParameterizedTypeReference<T> tipo) {
        return ejecutar(HttpMethod.PUT, url, queryParams, body, tipo, MediaType.APPLICATION_JSON);
    }

    public <T> T patchRequest(String url, Map<String, String> queryParams, Object body, Class<T> tipo) {
        return ejecutar(HttpMethod.PATCH, url, queryParams, body, ParameterizedTypeReference.forType(tipo), MediaType.APPLICATION_JSON);
    }

    public <T> T patchRequest(String url, Map<String, String> queryParams, Object body,
            ParameterizedTypeReference<T> tipo) {
        return ejecutar(HttpMethod.PATCH, url, queryParams, body, tipo, MediaType.APPLICATION_JSON);
    }

    public <T> T deleteRequest(String url, Map<String, String> queryParams, Class<T> tipo) {
        return ejecutar(HttpMethod.DELETE, url, queryParams, null, ParameterizedTypeReference.forType(tipo), MediaType.APPLICATION_JSON);
    }

    public <T> T deleteRequest(String url, Map<String, String> queryParams, ParameterizedTypeReference<T> tipo) {
        return ejecutar(HttpMethod.DELETE, url, queryParams, null, tipo, MediaType.APPLICATION_JSON);
    }

    /** POST multipart/form-data (por ejemplo una donación con fotos): cada parte puede ser un HttpEntity con su content-type. */
    public <T> T multipartRequest(String url, MultiValueMap<String, Object> partes, Class<T> tipo) {
        return ejecutar(HttpMethod.POST, url, null, partes, ParameterizedTypeReference.forType(tipo), MediaType.MULTIPART_FORM_DATA);
    }

    /**
     * Query GraphQL (POST /graphql; por ahora solo lo tiene donaciones). Devuelve el campo "data" de la respuesta.
     * GraphQL responde 200 aunque la query falle: si trae "errors", falla como lo haría la respuesta HTTP equivalente
     * según la clasificación del primero (BAD_REQUEST → 400, FORBIDDEN → 403, ...), con el mismo aviso y mensaje.
     * Las variables en null se pueden omitir: para GraphQL, un campo que no viene es null.
     */
    public JsonNode graphqlRequest(String query, Map<String, Object> variables) {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("query", query);
        if (variables != null && !variables.isEmpty()) {
            cuerpo.put("variables", variables);
        }
        JsonNode respuesta = postRequest(RUTA_GRAPHQL, null, cuerpo, JsonNode.class);
        if (respuesta == null) {
            throw fallar(HttpMethod.POST, RUTA_GRAPHQL, 0, MensajesError.RESPUESTA_INVALIDA, new ErrorGraphQl("sin cuerpo"));
        }
        JsonNode errores = respuesta.path("errors");
        if (errores.isArray() && !errores.isEmpty()) {
            JsonNode primero = errores.get(0);
            String clasificacion = primero.path("extensions").path("classification").asText("");
            int estado = estadoGraphQl(clasificacion);
            JsonNode mensaje = primero.path("message");
            throw fallar(HttpMethod.POST, RUTA_GRAPHQL, estado,
                    MensajesError.paraEstado(estado, mensaje.isTextual() ? mensaje.asText() : null),
                    new ErrorGraphQl(clasificacion));
        }
        return respuesta.path("data");
    }

    /** Estado HTTP equivalente a la clasificación de un error GraphQL (las de Spring GraphQL y las de graphql-java). */
    private static int estadoGraphQl(String clasificacion) {
        return switch (clasificacion) {
            case "BAD_REQUEST", "ValidationError", "InvalidSyntax" -> 400;
            case "UNAUTHORIZED" -> 401;
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            default -> 500;
        };
    }

    /** Causa de una ConexionException por un error en la respuesta GraphQL (solo para el log: lleva la clasificación). */
    private static final class ErrorGraphQl extends RuntimeException {
        ErrorGraphQl(String clasificacion) {
            super(clasificacion, null, false, false);
        }
    }

    private <T> T ejecutar(HttpMethod metodo, String url, Map<String, String> queryParams, Object body,
            ParameterizedTypeReference<T> tipo, MediaType contentType) {
        if (urlBase == null || urlBase.isBlank()) {
            throw fallar(metodo, url, 0, MensajesError.noConfigurado(servicio), null);
        }
        RestClient cliente = sinLimiteDeLectura ? clienteSinTimeout : clienteConTimeout;
        Map<String, String> params = queryParams == null ? Map.of() : queryParams;

        try {
            RestClient.RequestBodySpec pedido = cliente.method(metodo).uri(builder -> construirUri(builder, url, params));
            if (body != null) {
                pedido = pedido.contentType(contentType).body(body);
            }
            return pedido.retrieve().body(tipo);
        } catch (RestClientResponseException e) {
            int estado = e.getStatusCode().value();
            throw fallar(metodo, url, estado, MensajesError.paraEstado(estado, detalleDe(e)), e);
        } catch (ResourceAccessException e) {
            String mensaje = esTimeout(e) ? MensajesError.timeout(fabrica.timeoutSegundos()) : MensajesError.SIN_CONEXION;
            throw fallar(metodo, url, 0, mensaje, e);
        } catch (RestClientException e) {
            throw fallar(metodo, url, 0, MensajesError.RESPUESTA_INVALIDA, e);
        } catch (SesionVencidaException e) {
            throw e; // la maneja ManejadorSesionVencida: vuelve al login
        } catch (RuntimeException e) {
            // Por ejemplo, una ruta que no se puede armar o un body que no se puede serializar.
            throw fallar(metodo, url, 0, MensajesError.ERROR_INESPERADO, e);
        }
    }

    /**
     * Deja constancia en el log (servicio, método, ruta, estado y tipo de falla; sin query params, body ni mensaje), deja el aviso listo
     * (salvo {@link #sinAviso()}) y arma la excepción que el llamador lanza.
     */
    private ConexionException fallar(HttpMethod metodo, String url, int estado, String mensaje, Throwable causa) {
        // Sin el mensaje ni la causa completa: pueden traer el cuerpo de la respuesta (con datos personales).
        LOG.warn("Falló la conexión con {}: {} {} -> {} ({})", servicio, metodo, url,
                estado == 0 ? "sin respuesta" : estado, causa == null ? "URL no configurada" : causa.getClass().getSimpleName());
        if (mostrarAviso) {
            AvisosConexion.agregar(mensaje);
        }
        return new ConexionException(servicio, estado, mensaje, causa);
    }

    /** Campo {@code detail} del ProblemDetail del backend; null si el cuerpo está vacío, no es JSON o no lo trae. */
    private static String detalleDe(RestClientResponseException e) {
        try {
            String cuerpo = e.getResponseBodyAsString();
            if (cuerpo == null || cuerpo.isBlank()) {
                return null;
            }
            JsonNode detalle = LECTOR_JSON.readTree(cuerpo).path("detail");
            return detalle.isTextual() ? detalle.asText() : null;
        } catch (Exception ex) {
            return null;
        }
    }

    private static boolean esTimeout(Throwable e) {
        for (Throwable causa = e; causa != null; causa = causa.getCause()) {
            if (causa instanceof HttpTimeoutException || causa instanceof SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }

    /**
     * Agrega la ruta (con barra inicial) a la base y los query params como variables de la plantilla, que es lo
     * que hace que sus valores se codifiquen (espacios, &amp;, +, tildes). Los params nulos se omiten.
     */
    private static URI construirUri(UriBuilder builder, String url, Map<String, String> params) {
        builder.path(url.startsWith("/") ? url : "/" + url);
        Map<String, Object> valores = new HashMap<>();
        int indice = 0;
        for (Map.Entry<String, String> param : params.entrySet()) {
            if (param.getKey() == null || param.getValue() == null) {
                continue;
            }
            String variable = "p" + indice++;
            builder.queryParam(param.getKey(), "{" + variable + "}");
            valores.put(variable, param.getValue());
        }
        return builder.build(valores);
    }

    /** Vista inmutable de otra conexión: comparte sus clientes y cambia solo los flags. */
    private static final class Vista extends Conexion {

        Vista(Conexion origen, boolean sinLimiteDeLectura, boolean mostrarAviso) {
            super(origen.servicio, origen.urlBase, origen.fabrica, origen.clienteConTimeout,
                    origen.clienteSinTimeout, sinLimiteDeLectura, mostrarAviso);
        }

    }

}

package com.donatrack.autenticacion.keycloak.client;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.donatrack.autenticacion.config.KeycloakProperties;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.excepciones.ServicioExternoException;
import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.usuario.dominio.PedidoRecuperacion;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Cliente de la API de administración de Keycloak (Admin REST API). Se autentica como el cliente
 * {@code servicio-autenticacion} (client credentials), cuya service account tiene los roles de realm-management
 * para administrar usuarios.
 */
@Component
public class HttpKeycloakAdmin implements KeycloakAdmin {

    private static final Logger log = LoggerFactory.getLogger(HttpKeycloakAdmin.class);

    // Se renueva el token un poco antes de que venza.
    private static final long MARGEN_RENOVACION_SEGUNDOS = 30;
    // Tope de usuarios por rol que se piden de una vez (los admins son pocos).
    private static final int MAXIMO_POR_ROL = 1000;
    /** Atributo propio del usuario: tiene una contraseña temporal que debe cambiar en el primer ingreso. */
    static final String ATRIBUTO_CAMBIO_CONTRASENA = "debeCambiarContrasena";
    /** Atributos propios del "olvidé mi contraseña" pendiente: hash del secreto del link y vencimiento (ISO-8601). */
    static final String ATRIBUTO_RECUPERACION_HASH = "recuperacionHash";
    static final String ATRIBUTO_RECUPERACION_VENCIMIENTO = "recuperacionVencimiento";

    private final RestClient restClient;
    private final KeycloakProperties propiedades;
    private String token;
    private Instant vencimientoToken = Instant.EPOCH;

    public HttpKeycloakAdmin(RestClient.Builder builder, KeycloakProperties propiedades) {
        this.restClient = builder.baseUrl(propiedades.url()).build();
        this.propiedades = propiedades;
    }

    @Override
    public String crearUsuario(NuevoUsuario usuario) {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("username", usuario.email());
        cuerpo.put("email", usuario.email());
        cuerpo.put("firstName", textoOVacio(usuario.nombre()));
        cuerpo.put("lastName", textoOVacio(usuario.apellido()));
        cuerpo.put("enabled", true);
        // No se usa el "temporary" de Keycloak: con él el login por usuario y contraseña falla
        // ("Account is not fully set up"). El cambio obligatorio lo controla nuestro atributo.
        cuerpo.put("credentials", List.of(Map.of("type", "password", "value", usuario.contrasena(), "temporary", false)));
        if (usuario.debeCambiarContrasena()) {
            cuerpo.put("attributes", Map.of(ATRIBUTO_CAMBIO_CONTRASENA, List.of("true")));
        }
        try {
            URI ubicacion = restClient.post()
                .uri("/admin/realms/{realm}/users", propiedades.realm())
                .headers(headers -> headers.setBearerAuth(token()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .toBodilessEntity()
                .getHeaders()
                .getLocation();
            if (ubicacion == null) {
                throw new ServicioExternoException("Keycloak no devolvió el id del usuario creado", null);
            }
            // Location: .../admin/realms/{realm}/users/{id}
            String ruta = ubicacion.getPath();
            return ruta.substring(ruta.lastIndexOf('/') + 1);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictoException("Ya existe un usuario con el email " + usuario.email());
            }
            throw new ServicioExternoException("Keycloak rechazó el alta del usuario: " + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo crear el usuario en Keycloak", e);
        }
    }

    @Override
    public void asignarRol(String idUsuario, Rol rol) {
        try {
            Map<?, ?> representacionRol = restClient.get()
                .uri("/admin/realms/{realm}/roles/{rol}", propiedades.realm(), rol.name())
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .body(Map.class);
            restClient.post()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(representacionRol))
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo asignar el rol " + rol + " en Keycloak", e);
        }
    }

    @Override
    public void eliminarUsuario(String idUsuario) {
        try {
            restClient.delete()
                .uri("/admin/realms/{realm}/users/{id}", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo eliminar el usuario " + idUsuario + " en Keycloak", e);
        }
    }

    @Override
    public List<Usuario> listarConRol(Rol rol) {
        try {
            RepresentacionUsuario[] usuarios = restClient.get()
                .uri("/admin/realms/{realm}/roles/{rol}/users?briefRepresentation=false&first=0&max={max}",
                    propiedades.realm(), rol.name(), MAXIMO_POR_ROL)
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .body(RepresentacionUsuario[].class);
            return usuarios == null
                ? List.of()
                : List.of(usuarios).stream().map(usuario -> usuario.aUsuario(rol)).toList();
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudieron listar los usuarios con rol " + rol + " en Keycloak", e);
        }
    }

    @Override
    public Optional<Usuario> buscar(String idUsuario) {
        try {
            RepresentacionUsuario usuario = restClient.get()
                .uri("/admin/realms/{realm}/users/{id}", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .body(RepresentacionUsuario.class);
            return Optional.ofNullable(usuario).map(u -> u.aUsuario(rolDe(idUsuario)));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo consultar el usuario " + idUsuario + " en Keycloak", e);
        }
    }

    /** Rol de DonaTrack del usuario (el realm también le da roles propios de Keycloak, que se ignoran). */
    private Rol rolDe(String idUsuario) {
        try {
            RepresentacionRol[] roles = restClient.get()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .body(RepresentacionRol[].class);
            if (roles == null) {
                return null;
            }
            for (Rol rol : Rol.values()) {
                if (List.of(roles).stream().anyMatch(r -> rol.name().equals(r.name()))) {
                    return rol;
                }
            }
            return null;
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudieron consultar los roles del usuario " + idUsuario, e);
        }
    }

    @Override
    public void actualizarDatos(String idUsuario, String email, String nombre, String apellido) {
        Map<String, Object> cambios = Map.of(
            "username", email,
            "email", email,
            "firstName", textoOVacio(nombre),
            "lastName", textoOVacio(apellido));
        actualizar(idUsuario, cambios, "Ya existe un usuario con el email " + email);
    }

    @Override
    public void darDeBaja(String idUsuario) {
        actualizar(idUsuario, Map.of("enabled", false), "No se pudo dar de baja el usuario " + idUsuario);
    }

    @Override
    public void habilitar(String idUsuario) {
        actualizar(idUsuario, Map.of("enabled", true), "No se pudo habilitar el usuario " + idUsuario);
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        try {
            RepresentacionUsuario[] usuarios = restClient.get()
                .uri("/admin/realms/{realm}/users?email={email}&exact=true&briefRepresentation=false",
                    propiedades.realm(), email)
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .body(RepresentacionUsuario[].class);
            if (usuarios == null) {
                return Optional.empty();
            }
            return List.of(usuarios).stream()
                .filter(u -> u.email() != null && u.email().equalsIgnoreCase(email))
                .findFirst()
                .map(u -> u.aUsuario(rolDe(u.id())));
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo buscar el usuario " + email + " en Keycloak", e);
        }
    }

    @Override
    public void actualizarEmail(String idUsuario, String email) {
        actualizar(idUsuario, Map.of("username", email, "email", email), "Ya existe un usuario con el email " + email);
    }

    @Override
    public void cambiarContrasena(String idUsuario, String contrasena) {
        try {
            restClient.put()
                .uri("/admin/realms/{realm}/users/{id}/reset-password", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("type", "password", "value", contrasena, "temporary", false))
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException.BadRequest e) {
            throw new IllegalArgumentException("Keycloak rechazó la contraseña: " + e.getResponseBodyAsString());
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo cambiar la contraseña del usuario " + idUsuario, e);
        }
    }

    @Override
    public void marcarCambioDeContrasena(String idUsuario, boolean debeCambiar) {
        modificarAtributos(idUsuario, atributos -> {
            if (debeCambiar) {
                atributos.put(ATRIBUTO_CAMBIO_CONTRASENA, List.of("true"));
            } else {
                atributos.remove(ATRIBUTO_CAMBIO_CONTRASENA);
            }
        });
    }

    @Override
    public void guardarPedidoRecuperacion(String idUsuario, PedidoRecuperacion pedido) {
        modificarAtributos(idUsuario, atributos -> {
            atributos.put(ATRIBUTO_RECUPERACION_HASH, List.of(pedido.hashSecreto()));
            atributos.put(ATRIBUTO_RECUPERACION_VENCIMIENTO, List.of(pedido.vencimiento().toString()));
        });
    }

    @Override
    public Optional<PedidoRecuperacion> pedidoRecuperacion(String idUsuario) {
        RepresentacionUsuario usuario;
        try {
            usuario = restClient.get()
                .uri("/admin/realms/{realm}/users/{id}", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .body(RepresentacionUsuario.class);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo consultar el usuario " + idUsuario + " en Keycloak", e);
        }
        return Optional.ofNullable(usuario).flatMap(RepresentacionUsuario::pedidoRecuperacion);
    }

    @Override
    public void borrarPedidoRecuperacion(String idUsuario) {
        modificarAtributos(idUsuario, atributos -> {
            atributos.remove(ATRIBUTO_RECUPERACION_HASH);
            atributos.remove(ATRIBUTO_RECUPERACION_VENCIMIENTO);
        });
    }

    /** Keycloak reemplaza todos los atributos en cada PUT: se parte de la representación completa del usuario. */
    @SuppressWarnings("unchecked")
    private void modificarAtributos(String idUsuario, Consumer<Map<String, Object>> cambio) {
        Map<String, Object> representacion;
        try {
            representacion = restClient.get()
                .uri("/admin/realms/{realm}/users/{id}", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .retrieve()
                .body(Map.class);
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo consultar el usuario " + idUsuario + " en Keycloak", e);
        }
        if (representacion == null) {
            throw new ServicioExternoException("Keycloak no devolvió el usuario " + idUsuario, null);
        }
        Map<String, Object> atributos = new HashMap<>();
        Object actuales = representacion.get("attributes");
        if (actuales instanceof Map<?, ?> mapa) {
            atributos.putAll((Map<String, Object>) mapa);
        }
        cambio.accept(atributos);
        representacion.put("attributes", atributos);
        actualizar(idUsuario, representacion, "No se pudo actualizar el usuario " + idUsuario);
    }

    private void actualizar(String idUsuario, Map<String, Object> cambios, String mensajeConflicto) {
        try {
            restClient.put()
                .uri("/admin/realms/{realm}/users/{id}", propiedades.realm(), idUsuario)
                .headers(headers -> headers.setBearerAuth(token()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(cambios)
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictoException(mensajeConflicto);
            }
            throw new ServicioExternoException("Keycloak rechazó la modificación del usuario: " + e.getResponseBodyAsString(), e);
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo modificar el usuario " + idUsuario + " en Keycloak", e);
        }
    }


    /** Token del cliente servicio-autenticacion (client credentials), reutilizado hasta que esté por vencer. */
    private synchronized String token() {
        if (token != null && Instant.now().isBefore(vencimientoToken)) {
            return token;
        }
        MultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
        formulario.add("grant_type", "client_credentials");
        formulario.add("client_id", propiedades.clientId());
        formulario.add("client_secret", propiedades.clientSecret());
        try {
            RespuestaToken respuesta = restClient.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", propiedades.realm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formulario)
                .retrieve()
                .body(RespuestaToken.class);
            if (respuesta == null || respuesta.accessToken() == null) {
                throw new ServicioExternoException("Keycloak no devolvió un token", null);
            }
            this.token = respuesta.accessToken();
            this.vencimientoToken = Instant.now().plusSeconds(Math.max(0, respuesta.expiresIn() - MARGEN_RENOVACION_SEGUNDOS));
            return this.token;
        } catch (RestClientException e) {
            log.error("Keycloak no respondió al pedir el token de servicio: {}", e.getClass().getSimpleName());
            throw new ServicioExternoException("No se pudo obtener un token de Keycloak", e);
        }
    }

    private static String textoOVacio(String texto) {
        return texto == null ? "" : texto;
    }

    private record RespuestaToken(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("expires_in") long expiresIn
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RepresentacionRol(String name) {
    }

    /** UserRepresentation de Keycloak (solo los campos que se usan). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record RepresentacionUsuario(
        String id,
        String email,
        String firstName,
        String lastName,
        Boolean enabled,
        Long createdTimestamp,
        Map<String, List<String>> attributes
    ) {
        Usuario aUsuario(Rol rol) {
            LocalDate fechaAlta = createdTimestamp == null
                ? null
                : Instant.ofEpochMilli(createdTimestamp).atZone(ZoneId.systemDefault()).toLocalDate();
            boolean debeCambiar = attributes != null
                && attributes.getOrDefault(ATRIBUTO_CAMBIO_CONTRASENA, List.of()).contains("true");
            return new Usuario(id, email, firstName, lastName, rol, !Boolean.FALSE.equals(enabled), fechaAlta,
                debeCambiar);
        }

        Optional<PedidoRecuperacion> pedidoRecuperacion() {
            String hash = atributo(ATRIBUTO_RECUPERACION_HASH);
            String vencimiento = atributo(ATRIBUTO_RECUPERACION_VENCIMIENTO);
            if (hash == null || vencimiento == null) {
                return Optional.empty();
            }
            try {
                return Optional.of(new PedidoRecuperacion(hash, Instant.parse(vencimiento)));
            } catch (DateTimeParseException e) {
                return Optional.empty();
            }
        }

        private String atributo(String nombre) {
            if (attributes == null) {
                return null;
            }
            List<String> valores = attributes.getOrDefault(nombre, List.of());
            return valores.isEmpty() ? null : valores.get(0);
        }
    }
}

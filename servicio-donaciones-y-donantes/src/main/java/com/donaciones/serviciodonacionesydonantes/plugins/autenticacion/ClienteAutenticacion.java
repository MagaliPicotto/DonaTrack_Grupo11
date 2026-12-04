package com.donaciones.serviciodonacionesydonantes.plugins.autenticacion;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AutorizacionResponse;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoAutenticadoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AltaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.plugins.InterceptorTokenInterno;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AltaUsuarioLote;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.ResultadoAltaLote;

/**
 * Cliente del servicio de autenticación (con el token interno): autoriza los pedidos que llegan a este servicio y
 * mantiene los usuarios al día cuando cambian las personas (baja, cambio de email, importación).
 */
@Component
public class ClienteAutenticacion {

    private static final Logger log = LoggerFactory.getLogger(ClienteAutenticacion.class);

    private final RestClient restClient;

    public ClienteAutenticacion(RestClient.Builder builder, AutenticacionProperties propiedades,
            InterceptorTokenInterno tokenInterno) {
        this.restClient = builder.clone()
            .baseUrl(propiedades.url())
            .requestInterceptor(tokenInterno)
            .build();
    }

    /**
     * Crea el usuario de una persona que se está dando de alta. Con contraseña: la eligió la persona al registrarse.
     * Sin ella (null): alta por una persona administradora, autenticación genera una temporal y se la manda por mail.
     * Devuelve el id del usuario. ConflictoException (409) si el email ya tiene usuario.
     */
    public String crearUsuario(String email, String nombre, String apellido, Rol rol, String contrasena) {
        Map<String, Object> cuerpo = new java.util.HashMap<>();
        cuerpo.put("email", email);
        cuerpo.put("nombre", nombre);
        cuerpo.put("apellido", apellido);
        cuerpo.put("rol", rol.name());
        cuerpo.put("contrasena", contrasena);
        try {
            AltaUsuarioResponse respuesta = restClient.post()
                .uri("/usuarios")
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .body(AltaUsuarioResponse.class);
            if (respuesta == null || respuesta.idUsuario() == null) {
                throw new ServicioExternoException("El servicio de autenticación no devolvió el usuario creado", null);
            }
            return respuesta.idUsuario();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictoException("Ya hay un usuario con el email " + email + ".");
            }
            if (e.getStatusCode() == HttpStatus.BAD_REQUEST) {
                throw new SolicitudInvalidaException("Autenticación rechazó los datos del usuario: " + detalle(e));
            }
            log.warn("Falló la llamada al servicio de autenticación: operación=crearUsuario, estado={}", estado(e));
            throw new ServicioExternoException("El servicio de autenticación rechazó el alta del usuario", e);
        } catch (RestClientException e) {
            log.error("Falló la llamada al servicio de autenticación: operación=crearUsuario, estado={}", estado(e));
            throw new ServicioExternoException("No se pudo crear el usuario en el servicio de autenticación", e);
        }
    }

    /**
     * Emails de las personas administradoras activas, para avisarles de algo. Vacío si autenticación no responde:
     * el aviso no tiene que frenar la operación que lo dispara.
     */
    public List<String> emailsDeAdmins() {
        try {
            List<Map<String, Object>> admins = restClient.get()
                .uri("/admins")
                .retrieve()
                .body(new ParameterizedTypeReference<List<Map<String, Object>>>() { });
            if (admins == null) {
                return List.of();
            }
            return admins.stream()
                .map(admin -> admin.get("email"))
                .filter(email -> email instanceof String texto && !texto.isBlank())
                .map(String.class::cast)
                .toList();
        } catch (RestClientException e) {
            log.warn("Falló la llamada al servicio de autenticación: operación=emailsDeAdmins, estado={}", estado(e));
            return List.of();
        }
    }

    /** Borra un usuario recién creado, para deshacer un alta que falló después. No lanza: solo deja constancia. */
    public void eliminarUsuarioSinFallar(String idUsuario) {
        try {
            restClient.delete().uri("/usuarios/{id}", idUsuario).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Falló la llamada al servicio de autenticación: operación=eliminarUsuario (deshacer alta), usuario={}, estado={}",
                idUsuario, estado(e));
        }
    }

    /** Estado HTTP de la respuesta de autenticación, o "sin respuesta" si no se pudo conectar. */
    private static String estado(RestClientException e) {
        return e instanceof RestClientResponseException respuesta
            ? String.valueOf(respuesta.getStatusCode().value())
            : "sin respuesta (" + e.getClass().getSimpleName() + ")";
    }

    private static String detalle(HttpClientErrorException e) {
        String cuerpo = e.getResponseBodyAsString();
        int i = cuerpo.indexOf("\"detail\":\"");
        if (i < 0) {
            return e.getStatusText();
        }
        int desde = i + "\"detail\":\"".length();
        int hasta = cuerpo.indexOf('"', desde);
        return hasta > desde ? cuerpo.substring(desde, hasta) : e.getStatusText();
    }

    /**
     * Le pregunta a autenticación si el dueño del token puede usar un endpoint que exige esos roles (vacío: solo
     * identificarlo). Devuelve quién es. NoAutenticadoException (401) si el token es inválido; SinPermisoException
     * (403) si no tiene el rol; ServicioExternoException (502) si autenticación no responde.
     */
    public UsuarioLogueado autorizar(String token, List<Rol> roles) {
        AutorizacionResponse respuesta;
        try {
            respuesta = restClient.post()
                .uri("/tokens/autorizacion")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("token", token, "roles", roles.stream().map(Rol::name).toList()))
                .retrieve()
                .body(AutorizacionResponse.class);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new NoAutenticadoException("El token es inválido, venció o la sesión fue cerrada.");
        } catch (HttpClientErrorException.Forbidden e) {
            throw new SinPermisoException("No tenés permiso para realizar esta operación.");
        } catch (RestClientException e) {
            log.error("Falló la llamada al servicio de autenticación: operación=autorizar, estado={}", estado(e));
            throw new ServicioExternoException("No se pudo autorizar el pedido en el servicio de autenticación", e);
        }
        if (respuesta == null) {
            throw new ServicioExternoException("El servicio de autenticación respondió vacío", null);
        }
        return new UsuarioLogueado(respuesta.idUsuario(), respuesta.email(), respuesta.rol());
    }

    /**
     * Le da el rol a un usuario que entró con Google y completó su registro (DONANTE o ENTIDAD_BENEFICIARIA). Si ya
     * tiene ese rol no pasa nada. ConflictoException (409) si ya tiene otro.
     */
    public void asignarRol(String idUsuario, Rol rol) {
        try {
            restClient.put()
                .uri("/usuarios/{id}/rol", idUsuario)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("rol", rol.name()))
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictoException("Tu usuario ya tiene otro rol en DonaTrack.");
            }
            log.warn("Falló la llamada al servicio de autenticación: operación=asignarRol, usuario={}, estado={}", idUsuario, estado(e));
            throw new ServicioExternoException("El servicio de autenticación rechazó el rol del usuario", e);
        } catch (RestClientException e) {
            log.error("Falló la llamada al servicio de autenticación: operación=asignarRol, usuario={}, estado={}", idUsuario, estado(e));
            throw new ServicioExternoException("No se pudo asignar el rol en el servicio de autenticación", e);
        }
    }

    /** Deshabilita el usuario de una persona dada de baja. */
    public void deshabilitarUsuario(String idUsuario) {
        try {
            restClient.patch().uri("/usuarios/{id}/deshabilitar", idUsuario).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            // El usuario ya no existe en Keycloak: no hay nada que deshabilitar.
        } catch (RestClientException e) {
            log.error("Falló la llamada al servicio de autenticación: operación=deshabilitarUsuario, usuario={}, estado={}", idUsuario, estado(e));
            throw new ServicioExternoException("No se pudo deshabilitar el usuario en el servicio de autenticación", e);
        }
    }

    /** Vuelve a habilitar el usuario de una persona reactivada. */
    public void habilitarUsuario(String idUsuario) {
        try {
            restClient.patch().uri("/usuarios/{id}/habilitar", idUsuario).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            // El usuario ya no existe en Keycloak: la persona queda activa sin usuario (se le puede dar uno nuevo).
        } catch (RestClientException e) {
            log.error("Falló la llamada al servicio de autenticación: operación=habilitarUsuario, usuario={}, estado={}", idUsuario, estado(e));
            throw new ServicioExternoException("No se pudo habilitar el usuario en el servicio de autenticación", e);
        }
    }

    /** Cambia el email de ingreso del usuario. ConflictoException si ya lo usa otro usuario. */
    public void cambiarEmail(String idUsuario, String email) {
        try {
            restClient.patch()
                .uri("/usuarios/{id}/email", idUsuario)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email))
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictoException("El email " + email + " ya lo usa otro usuario.");
            }
            log.warn("Falló la llamada al servicio de autenticación: operación=cambiarEmail, usuario={}, estado={}", idUsuario, estado(e));
            throw new ServicioExternoException("El servicio de autenticación rechazó el cambio de email", e);
        } catch (RestClientException e) {
            log.error("Falló la llamada al servicio de autenticación: operación=cambiarEmail, usuario={}, estado={}", idUsuario, estado(e));
            throw new ServicioExternoException("No se pudo cambiar el email en el servicio de autenticación", e);
        }
    }

    /** Da usuario a un lote de personas (hasta 500). Idempotente por email del lado de autenticación. */
    public List<ResultadoAltaLote> darUsuarios(List<AltaUsuarioLote> personas) {
        try {
            List<ResultadoAltaLote> resultados = restClient.post()
                .uri("/usuarios/lote")
                .contentType(MediaType.APPLICATION_JSON)
                .body(personas)
                .retrieve()
                .body(new ParameterizedTypeReference<List<ResultadoAltaLote>>() { });
            return resultados == null ? List.of() : resultados;
        } catch (RestClientException e) {
            log.error("Falló la llamada al servicio de autenticación: operación=darUsuarios, lote={}, estado={}", personas.size(), estado(e));
            throw new ServicioExternoException("No se pudo dar usuarios en el servicio de autenticación", e);
        }
    }
}

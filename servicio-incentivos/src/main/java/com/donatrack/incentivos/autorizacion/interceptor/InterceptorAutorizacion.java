package com.donatrack.incentivos.autorizacion.interceptor;

import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.donatrack.incentivos.autorizacion.anotaciones.Publico;
import com.donatrack.incentivos.autorizacion.anotaciones.Roles;
import com.donatrack.incentivos.autorizacion.dominio.UsuarioLogueado;
import com.donatrack.incentivos.autorizacion.dominio.Rol;
import com.donatrack.incentivos.config.AutenticacionProperties;
import com.donatrack.incentivos.autorizacion.service.GestorUsuarioActual;
import com.donatrack.incentivos.excepciones.NoAutenticadoException;
import com.donatrack.incentivos.excepciones.SinPermisoException;
import com.donatrack.incentivos.autenticacion.client.ClienteAutenticacion;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Corre antes de cada endpoint y lee sus anotaciones (primero las del método; si no tiene, las de la clase). Los
 * permisos de los usuarios los decide el servicio de autenticación: acá solo se le pasa el token y los roles que pide
 * el endpoint. El token interno (otro servicio de DonaTrack) se compara acá, sin llamar a autenticación.
 * <ul>
 *   <li>{@link Publico}: pasa. Si trae token se identifica a quien pide, pero un token inválido no lo frena.</li>
 *   <li>{@link Roles}: sin token → 401. Con token, autenticación responde quién es (pasa), 401 o 403.</li>
 *   <li>Ninguna: se rechaza (403). Así, un endpoint al que se le olvidó la anotación no queda abierto.</li>
 * </ul>
 * Quien pide queda en {@link GestorUsuarioActual} para el controller.
 */
@Component
public class InterceptorAutorizacion implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(InterceptorAutorizacion.class);
    private static final String PREFIJO = "Bearer ";

    private final ClienteAutenticacion clienteAutenticacion;
    private final GestorUsuarioActual usuarioActual;
    private final byte[] tokenInterno;

    public InterceptorAutorizacion(ClienteAutenticacion clienteAutenticacion, GestorUsuarioActual usuarioActual,
            AutenticacionProperties propiedades) {
        this.clienteAutenticacion = clienteAutenticacion;
        this.usuarioActual = usuarioActual;
        this.tokenInterno = propiedades.tokenInterno().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest pedido, HttpServletResponse respuesta, Object handler) {
        if (!(handler instanceof HandlerMethod metodo)) {
            return true;
        }
        String token = leerToken(pedido);

        if (anotacion(metodo, Publico.class) != null) {
            usuarioActual.guardar(identificarSiSePuede(token));
            return true;
        }

        Roles roles = anotacion(metodo, Roles.class);
        if (roles == null) {
            log.error("{} no tiene @Roles ni @Publico: se rechaza.", metodo.getShortLogMessage());
            throw new SinPermisoException("No tenés permiso para realizar esta operación.");
        }
        if (token == null) {
            throw new NoAutenticadoException("Se requiere un token válido (Authorization: Bearer <token>).");
        }
        if (esTokenInterno(token)) {
            if (!List.of(roles.value()).contains(Rol.SERVICIO)) {
                throw new SinPermisoException("No tenés permiso para realizar esta operación.");
            }
            usuarioActual.guardar(servicio());
            return true;
        }
        usuarioActual.guardar(clienteAutenticacion.autorizar(token, List.of(roles.value())));
        return true;
    }

    /** Token del encabezado {@code Authorization: Bearer <token>}, o null si no viene. */
    private static String leerToken(HttpServletRequest pedido) {
        String encabezado = pedido.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado == null || !encabezado.regionMatches(true, 0, PREFIJO, 0, PREFIJO.length())) {
            return null;
        }
        String token = encabezado.substring(PREFIJO.length()).trim();
        return token.isEmpty() ? null : token;
    }

    /** En los endpoints públicos: quién pide si se puede saber, o null (anónimo). */
    private UsuarioLogueado identificarSiSePuede(String token) {
        if (token == null) {
            return null;
        }
        if (esTokenInterno(token)) {
            return servicio();
        }
        try {
            return clienteAutenticacion.autorizar(token, List.of());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Otro servicio de DonaTrack: no tiene id ni email, solo el rol SERVICIO. */
    private static UsuarioLogueado servicio() {
        return new UsuarioLogueado(null, null, Rol.SERVICIO);
    }

    /** Comparación en tiempo constante, para no dar pistas del token interno por el tiempo de respuesta. */
    private boolean esTokenInterno(String token) {
        return MessageDigest.isEqual(tokenInterno, token.getBytes(StandardCharsets.UTF_8));
    }

    private static <A extends Annotation> A anotacion(HandlerMethod metodo, Class<A> tipo) {
        A delMetodo = metodo.getMethodAnnotation(tipo);
        return delMetodo != null ? delMetodo : metodo.getBeanType().getAnnotation(tipo);
    }
}

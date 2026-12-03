package com.donaciones.serviciodonacionesydonantes.autorizacion.interceptor;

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
import org.springframework.web.servlet.function.HandlerFunction;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.AutenticacionProperties;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoAutenticadoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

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
 *   <li>GraphQL (/graphql): sin token pasa como anónimo; con token, tiene que ser válido (si no, 401). Qué ve cada
 *       uno lo decide cada query.</li>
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
        if (handler instanceof HandlerFunction<?>) {
            // Las únicas rutas funcionales son las de GraphQL (/graphql y /graphiql). Cada query decide qué ve quien
            // pide (por ejemplo, AlcanceDonaciones).
            usuarioActual.guardar(identificarGraphQl(leerToken(pedido)));
            return true;
        }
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

    /**
     * En GraphQL: sin token es anónimo (la landing y el mapa), pero un token que viene tiene que ser válido. Si no,
     * 401 (o el error de autenticación), igual que en un endpoint con @Roles: así el front se entera de que la sesión
     * ya no sirve y no muestra la vista pública como si fuera la del usuario.
     */
    private UsuarioLogueado identificarGraphQl(String token) {
        if (token == null) {
            return null;
        }
        if (esTokenInterno(token)) {
            return servicio();
        }
        return clienteAutenticacion.autorizar(token, List.of());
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

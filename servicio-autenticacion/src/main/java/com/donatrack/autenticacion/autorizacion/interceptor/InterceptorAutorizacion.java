package com.donatrack.autenticacion.autorizacion.interceptor;

import java.lang.annotation.Annotation;
import java.util.Arrays;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.donatrack.autenticacion.autorizacion.anotaciones.Publico;
import com.donatrack.autenticacion.autorizacion.anotaciones.Roles;
import com.donatrack.autenticacion.autorizacion.models.Rol;
import com.donatrack.autenticacion.autorizacion.models.UsuarioLogueado;
import com.donatrack.autenticacion.autorizacion.services.GestorUsuarioActual;
import com.donatrack.autenticacion.excepciones.AccesoDenegadoException;
import com.donatrack.autenticacion.excepciones.CredencialesInvalidasException;
import com.donatrack.autenticacion.tokens.dto.AutorizacionResponse;
import com.donatrack.autenticacion.tokens.service.AutorizadorTokens;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Corre antes de cada endpoint y lee sus anotaciones (primero las del método; si no tiene, las de la clase). Es el
 * mismo esquema que el resto de los servicios, pero acá no hace falta una llamada HTTP: el que decide es este mismo
 * servicio ({@link AutorizadorTokens}).
 * <ul>
 *   <li>{@link Publico}: pasa. Si trae token se identifica a quien pide, pero un token inválido no lo frena.</li>
 *   <li>{@link Roles}: sin token o inválido → 401; con un rol que no está en la lista → 403.</li>
 *   <li>Ninguna: se rechaza (403). Así, un endpoint al que se le olvidó la anotación no queda abierto.</li>
 * </ul>
 * Quien pide queda en {@link GestorUsuarioActual} para el controller.
 */
@Component
public class InterceptorAutorizacion implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(InterceptorAutorizacion.class);
    private static final String PREFIJO = "Bearer ";

    private final AutorizadorTokens autorizadorTokens;
    private final GestorUsuarioActual usuarioActual;

    public InterceptorAutorizacion(AutorizadorTokens autorizadorTokens, GestorUsuarioActual usuarioActual) {
        this.autorizadorTokens = autorizadorTokens;
        this.usuarioActual = usuarioActual;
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
            throw new AccesoDenegadoException("No tenés permiso para realizar esta operación.");
        }
        if (token == null) {
            throw new CredencialesInvalidasException("Se requiere un token válido (Authorization: Bearer <token>).");
        }
        List<String> nombres = Arrays.stream(roles.value()).map(Rol::name).toList();
        usuarioActual.guardar(logueado(autorizadorTokens.autorizar(token, nombres)));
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
        try {
            return logueado(autorizadorTokens.autorizar(token, List.of()));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static UsuarioLogueado logueado(AutorizacionResponse respuesta) {
        return new UsuarioLogueado(respuesta.idUsuario(), respuesta.email(), Rol.valueOf(respuesta.rol()));
    }

    private static <A extends Annotation> A anotacion(HandlerMethod metodo, Class<A> tipo) {
        A delMetodo = metodo.getMethodAnnotation(tipo);
        return delMetodo != null ? delMetodo : metodo.getBeanType().getAnnotation(tipo);
    }
}

package com.donatrack.cliente.seguridad;

import java.security.SecureRandom;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Iniciar sesión con Google. El front no habla con Google ni con Keycloak: le pide a autenticación la dirección a la
 * que mandar el navegador y, a la vuelta, le pasa el código de un solo uso para que lo cambie por los tokens.
 * <ol>
 *   <li>{@link #urlDeInicio}: genera un {@code state} al azar, lo guarda en la sesión y devuelve la dirección.</li>
 *   <li>{@link #ingresar}: a la vuelta, comprueba que el {@code state} sea el guardado (así nadie puede meter en tu
 *       sesión un código suyo) y deja al usuario logueado. Sin rol: tiene que completar su registro.</li>
 *   <li>{@link #renovarSesion}: después de completar el registro, pide tokens nuevos (ya con el rol).</li>
 * </ol>
 */
@Component
public class IngresoConGoogle {

    private static final Logger log = LoggerFactory.getLogger(IngresoConGoogle.class);

    static final String ESTADO = "dt.google.state";
    private static final String VUELTA = "/login/google/vuelta";

    private final ClienteAutenticacion autenticacion;
    private final ProveedorAutenticacionDonaTrack proveedor;
    private final SecurityContextRepository repositorio = new HttpSessionSecurityContextRepository();
    private final SecureRandom aleatorio = new SecureRandom();

    public IngresoConGoogle(ClienteAutenticacion autenticacion, ProveedorAutenticacionDonaTrack proveedor) {
        this.autenticacion = autenticacion;
        this.proveedor = proveedor;
    }

    public String urlDeInicio(HttpServletRequest pedido) {
        byte[] bytes = new byte[24];
        aleatorio.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        pedido.getSession(true).setAttribute(ESTADO, state);
        return autenticacion.urlInicioGoogle(vuelta(pedido), state);
    }

    /** Vuelta de Google. EstadoInvalidoException si el state no es el que se guardó al ir (o ya se usó). */
    public UsuarioWeb ingresar(String codigo, String state, HttpServletRequest pedido, HttpServletResponse respuesta) {
        HttpSession sesion = pedido.getSession(false);
        Object esperado = sesion == null ? null : sesion.getAttribute(ESTADO);
        if (sesion != null) {
            sesion.removeAttribute(ESTADO);
        }
        if (esperado == null || !esperado.equals(state)) {
            log.warn("Ingreso con Google rechazado: el state no corresponde a este navegador");
            throw new EstadoInvalidoException();
        }
        UsuarioWeb usuario = guardar(proveedor.autenticacionDe(autenticacion.loginGoogle(codigo, vuelta(pedido))),
            pedido, respuesta);
        if (usuario != null) {
            log.info("Ingreso con Google: usuario {} con rol {}", usuario.getIdUsuario(), usuario.getRol());
        }
        return usuario;
    }

    /** Tokens nuevos para el usuario logueado (después de completar el registro ya traen el rol). */
    public UsuarioWeb renovarSesion(HttpServletRequest pedido, HttpServletResponse respuesta) {
        UsuarioWeb actual = UsuarioActual.obtener();
        UsuarioWeb usuario = guardar(
            proveedor.autenticacionDe(autenticacion.refrescar(actual.getTokens().refreshToken())), pedido, respuesta);
        if (usuario != null) {
            log.info("Sesión renovada tras completar el registro: usuario {} con rol {}", usuario.getIdUsuario(),
                usuario.getRol());
        }
        return usuario;
    }

    private UsuarioWeb guardar(Authentication autenticado, HttpServletRequest pedido, HttpServletResponse respuesta) {
        if (pedido.getSession(false) != null) {
            pedido.changeSessionId();
        }
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticado);
        SecurityContextHolder.setContext(contexto);
        repositorio.saveContext(contexto, pedido, respuesta);
        return (UsuarioWeb) autenticado.getPrincipal();
    }

    private static String vuelta(HttpServletRequest pedido) {
        return ServletUriComponentsBuilder.fromContextPath(pedido).path(VUELTA).toUriString();
    }

    /** La vuelta de Google no trae el state que se guardó al ir. */
    public static class EstadoInvalidoException extends RuntimeException {
        public EstadoInvalidoException() {
            super("La vuelta de Google no corresponde a un inicio de sesión de este navegador.");
        }
    }
}

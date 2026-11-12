package com.donaciones.serviciodonacionesydonantes.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Identifica a quien hace el pedido a partir de {@code Authorization: Bearer <token>}:
 * <ul>
 *   <li>Token interno (compartido por los servicios) → rol SERVICIO.</li>
 *   <li>Cualquier otro → se valida como token de usuario; si está activo, rol de DonaTrack del usuario; si no, 401.</li>
 *   <li>Sin token → anónimo: solo llega a los endpoints públicos.</li>
 * </ul>
 * Si el token no se puede validar (autenticación o Keycloak caídos) responde 503: ante la duda, no se deja pasar.
 */
public class FiltroAutenticacion extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(FiltroAutenticacion.class);
    private static final String PREFIJO = "Bearer ";

    private final byte[] tokenInterno;
    private final ValidadorTokensUsuario validador;

    public FiltroAutenticacion(String tokenInterno, ValidadorTokensUsuario validador) {
        if (tokenInterno == null || tokenInterno.isBlank()) {
            throw new IllegalStateException("Falta configurar el token interno (INTERNAL_API_TOKEN).");
        }
        this.tokenInterno = tokenInterno.getBytes(StandardCharsets.UTF_8);
        this.validador = validador;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String encabezado = pedido.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado == null || !encabezado.regionMatches(true, 0, PREFIJO, 0, PREFIJO.length())) {
            cadena.doFilter(pedido, respuesta);
            return;
        }
        String token = encabezado.substring(PREFIJO.length()).trim();

        if (esTokenInterno(token)) {
            autenticar(UsuarioAutenticado.SERVICIO);
            cadena.doFilter(pedido, respuesta);
            return;
        }

        ResultadoValidacion resultado;
        try {
            resultado = validador.validar(token);
        } catch (RuntimeException e) {
            log.warn("No se pudo validar el token: {}", e.getMessage());
            RespuestasSeguridad.escribir(respuesta, HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo validar el token en este momento. Intentá de nuevo más tarde.");
            return;
        }
        if (resultado == null || !resultado.activo()) {
            RespuestasSeguridad.escribir(respuesta, HttpStatus.UNAUTHORIZED,
                "El token es inválido, venció o la sesión fue cerrada.");
            return;
        }
        autenticar(new UsuarioAutenticado(resultado.idUsuario(), resultado.email(), resultado.rol()));
        cadena.doFilter(pedido, respuesta);
    }

    /** Comparación en tiempo constante para no filtrar información del token por el tiempo de respuesta. */
    private boolean esTokenInterno(String token) {
        return MessageDigest.isEqual(tokenInterno, token.getBytes(StandardCharsets.UTF_8));
    }

    private static void autenticar(UsuarioAutenticado usuario) {
        List<SimpleGrantedAuthority> autoridades = usuario.rol() == null
            ? List.of()
            : List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol()));
        var autenticacion = new UsernamePasswordAuthenticationToken(usuario, null, autoridades);
        SecurityContextHolder.getContext().setAuthentication(autenticacion);
    }
}

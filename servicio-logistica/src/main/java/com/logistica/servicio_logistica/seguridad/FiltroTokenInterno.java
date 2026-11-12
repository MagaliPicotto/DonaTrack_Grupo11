package com.logistica.servicio_logistica.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Logística solo la llama el broker, con el token interno ({@code Authorization: Bearer <token>}). No valida tokens
 * de usuario: está desplegada en Render y no tiene acceso al servicio de autenticación ni a Keycloak; los usuarios
 * llegan a sus datos a través del broker, que es quien valida sus permisos.
 */
public class FiltroTokenInterno extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final byte[] tokenInterno;

    public FiltroTokenInterno(String tokenInterno) {
        if (tokenInterno == null || tokenInterno.isBlank()) {
            throw new IllegalStateException("Falta configurar el token interno (INTERNAL_API_TOKEN).");
        }
        this.tokenInterno = tokenInterno.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String encabezado = pedido.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado != null && encabezado.regionMatches(true, 0, PREFIJO, 0, PREFIJO.length())) {
            byte[] token = encabezado.substring(PREFIJO.length()).trim().getBytes(StandardCharsets.UTF_8);
            // Comparación en tiempo constante.
            if (MessageDigest.isEqual(tokenInterno, token)) {
                var autenticacion = new UsernamePasswordAuthenticationToken("servicio", null,
                    List.of(new SimpleGrantedAuthority("ROLE_SERVICIO")));
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            }
        }
        cadena.doFilter(pedido, respuesta);
    }
}

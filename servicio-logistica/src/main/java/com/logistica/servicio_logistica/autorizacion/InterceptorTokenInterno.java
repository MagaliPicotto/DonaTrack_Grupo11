package com.logistica.servicio_logistica.autorizacion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Logística solo la llaman otros servicios de DonaTrack (el broker), nunca un usuario. Por eso no le pregunta nada al
 * servicio de autenticación: alcanza con comparar el token interno que comparten todos los servicios. Sin token o con
 * otro token responde 401.
 */
@Component
public class InterceptorTokenInterno implements HandlerInterceptor {

    private static final String PREFIJO = "Bearer ";

    private final byte[] tokenInterno;

    public InterceptorTokenInterno(@Value("${app.token-interno}") String tokenInterno) {
        if (tokenInterno == null || tokenInterno.isBlank()) {
            throw new IllegalStateException("Falta configurar el token interno (INTERNAL_API_TOKEN).");
        }
        this.tokenInterno = tokenInterno.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest pedido, HttpServletResponse respuesta, Object handler) throws IOException {
        if (esTokenInterno(pedido.getHeader(HttpHeaders.AUTHORIZATION))) {
            return true;
        }
        respuesta.setStatus(HttpStatus.UNAUTHORIZED.value());
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.getWriter().write("{\"status\":401,\"title\":\"Unauthorized\","
            + "\"detail\":\"Solo otros servicios de DonaTrack pueden usar este servicio (token interno).\"}");
        return false;
    }

    /** Comparación en tiempo constante, para no dar pistas del token por el tiempo de respuesta. */
    private boolean esTokenInterno(String encabezado) {
        if (encabezado == null || !encabezado.regionMatches(true, 0, PREFIJO, 0, PREFIJO.length())) {
            return false;
        }
        byte[] token = encabezado.substring(PREFIJO.length()).trim().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(tokenInterno, token);
    }
}

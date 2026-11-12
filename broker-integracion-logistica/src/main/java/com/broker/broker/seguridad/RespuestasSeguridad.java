package com.broker.broker.seguridad;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

/** Respuestas de error de la seguridad (401, 403, 503) en formato ProblemDetail. */
public final class RespuestasSeguridad {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private RespuestasSeguridad() {
    }

    public static void escribir(HttpServletResponse respuesta, HttpStatus estado, String detalle) throws IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        if (estado == HttpStatus.UNAUTHORIZED) {
            respuesta.setHeader("WWW-Authenticate", "Bearer");
        }
        respuesta.getOutputStream().write(JSON.writeValueAsBytes(ProblemDetail.forStatusAndDetail(estado, detalle)));
    }

    public static AuthenticationEntryPoint noAutenticado() {
        return (pedido, respuesta, e) -> escribir(respuesta, HttpStatus.UNAUTHORIZED,
            "Se requiere un token válido (Authorization: Bearer <token>).");
    }

    public static AccessDeniedHandler accesoDenegado() {
        return (pedido, respuesta, e) -> escribir(respuesta, HttpStatus.FORBIDDEN,
            "No tenés permiso para realizar esta operación.");
    }
}

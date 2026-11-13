package com.donatrack.cliente.conexiones.errores;

import java.net.URI;
import java.net.URISyntaxException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Red de seguridad para los {@link ConexionException} que el controller no capturó: deja el aviso listo y vuelve
 * a la página anterior; si no hay una página anterior válida, muestra una página mínima de error.
 */
@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE) // para que otro handler genérico, si aparece, no se quede con estas excepciones
public class ConexionExceptionHandler {

    @ExceptionHandler(ConexionException.class)
    public String manejar(ConexionException e, HttpServletRequest request, HttpServletResponse response) {
        // Si la excepción salió de una conexión sinAviso() todavía no hay aviso; si ya estaba, no se repite.
        AvisosConexion.agregar(e.getMessage());

        String destino = paginaAnterior(request);
        if (destino != null) {
            return "redirect:" + destino;
        }
        response.setStatus(HttpStatus.BAD_GATEWAY.value());
        return "error-conexion";
    }

    /**
     * Ruta (y query) del {@code Referer}, solo si es del mismo host, distinta de la URL actual y no puede
     * interpretarse como otro sitio (sin redirect abierto, sin bucles). Si no, null.
     */
    private static String paginaAnterior(HttpServletRequest request) {
        String referer = request.getHeader(HttpHeaders.REFERER);
        if (referer == null || referer.isBlank()) {
            return null;
        }
        URI uri;
        try {
            uri = new URI(referer);
        } catch (URISyntaxException ex) {
            return null;
        }
        if (uri.getHost() == null || !uri.getHost().equalsIgnoreCase(request.getServerName())) {
            return null;
        }
        String ruta = uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath();
        if (ruta.startsWith("//") || ruta.startsWith("/\\")) {
            return null;
        }
        String destino = uri.getRawQuery() == null ? ruta : ruta + "?" + uri.getRawQuery();
        String actual = request.getRequestURI()
                + (request.getQueryString() == null ? "" : "?" + request.getQueryString());
        // Un POST que falla vuelve al formulario aunque sea la misma URL (el GET la muestra); solo un GET que
        // falla y vendría de sí mismo se corta, para no entrar en un bucle.
        boolean esGet = "GET".equalsIgnoreCase(request.getMethod());
        return esGet && destino.equals(actual) ? null : destino;
    }

}

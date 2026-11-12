package com.donatrack.cliente.seguridad;

import java.io.IOException;
import java.util.List;

import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Quien ingresó con una contraseña temporal (alta por admin, CSV, chofer o recuperación) no puede usar el sistema
 * hasta elegir una nueva: cualquier página lo lleva a cambiar la contraseña.
 */
public class FiltroCambioContrasena extends OncePerRequestFilter {

    static final String PAGINA_CAMBIO = "/cuenta/cambiar-contrasena";
    private static final List<String> PERMITIDAS = List.of(PAGINA_CAMBIO, "/logout", "/css/", "/js/", "/img/", "/error");

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        UsuarioWeb usuario = UsuarioActual.obtener();
        String ruta = pedido.getRequestURI().substring(pedido.getContextPath().length());
        if (usuario != null && usuario.isDebeCambiarContrasena() && PERMITIDAS.stream().noneMatch(ruta::startsWith)) {
            respuesta.sendRedirect(pedido.getContextPath() + PAGINA_CAMBIO);
            return;
        }
        cadena.doFilter(pedido, respuesta);
    }
}

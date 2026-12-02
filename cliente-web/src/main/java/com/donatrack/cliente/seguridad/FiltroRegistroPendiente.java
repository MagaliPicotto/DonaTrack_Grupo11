package com.donatrack.cliente.seguridad;

import java.io.IOException;
import java.util.List;

import org.springframework.web.filter.OncePerRequestFilter;

import com.donatrack.cliente.web.PanelesPorRol;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Quien entró con Google por primera vez y todavía no eligió si es donante o entidad no puede usar el sistema: cualquier
 * página lo lleva a completar su registro (o puede cerrar sesión).
 */
public class FiltroRegistroPendiente extends OncePerRequestFilter {

    private static final List<String> PERMITIDAS = List.of(PanelesPorRol.COMPLETAR_REGISTRO, "/logout", "/css/", "/js/",
        "/img/", "/vendor/", "/favicon.ico", "/error");

    @Override
    protected void doFilterInternal(HttpServletRequest pedido, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        UsuarioWeb usuario = UsuarioActual.obtener();
        String ruta = pedido.getRequestURI().substring(pedido.getContextPath().length());
        if (usuario != null && UsuarioWeb.REGISTRO_PENDIENTE.equals(usuario.getRol())
                && PERMITIDAS.stream().noneMatch(ruta::startsWith)) {
            respuesta.sendRedirect(pedido.getContextPath() + PanelesPorRol.COMPLETAR_REGISTRO);
            return;
        }
        cadena.doFilter(pedido, respuesta);
    }
}

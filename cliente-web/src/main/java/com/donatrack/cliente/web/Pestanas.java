package com.donatrack.cliente.web;

import org.springframework.web.util.UriComponentsBuilder;

import com.donatrack.cliente.ui.Ui.ItemTab;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Pestañas de un listado que cambian un parámetro del pedido (por ejemplo estado=activos / estado=bajas). El link de
 * cada pestaña conserva la búsqueda, el orden y el tamaño de página, y vuelve a la primera página.
 */
public final class Pestanas {

    private Pestanas() {
    }

    /** @param cantidad se muestra entre paréntesis ("Dados de baja (3)"); null para no mostrarla */
    public static ItemTab pestana(HttpServletRequest pedido, String parametro, String valor, String etiqueta,
                                  Long cantidad, String icono) {
        String href = UriComponentsBuilder.fromPath(pedido.getRequestURI()).query(pedido.getQueryString())
                .replaceQueryParam(parametro, valor)
                .replaceQueryParam("pagina", 0)
                .build().toUriString();
        return new ItemTab(valor, cantidad == null ? etiqueta : etiqueta + " (" + cantidad + ")", icono, href);
    }
}

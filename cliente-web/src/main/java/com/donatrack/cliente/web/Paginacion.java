package com.donatrack.cliente.web;

import java.util.List;

import org.springframework.web.util.UriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Controles de paginación de un listado (fragments/paginacion): página actual, totales, links a la anterior y la
 * siguiente y el selector de cuántos mostrar por página. Los links conservan los demás parámetros del pedido
 * (búsqueda y filtros) y cambian solo "pagina" y "tamanio".
 *
 * @param numero página actual, desde 1 (para mostrar)
 */
public record Paginacion(int numero, int totalPaginas, long totalElementos, int tamanio, String anterior,
        String siguiente, List<Tamanio> tamanios) {

    /** Tamaños de página que se pueden elegir en cualquier listado (el servicio de donaciones acepta hasta 100). */
    public static final List<Integer> TAMANIOS = List.of(10, 20, 50, 100);
    public static final int TAMANIO_POR_DEFECTO = 20;

    public record Tamanio(int valor, String url, boolean activo) {
    }

    /** El tamaño pedido si es uno de los permitidos; si no, el de por defecto. */
    public static int tamanioValido(Integer tamanio) {
        return tamanio != null && TAMANIOS.contains(tamanio) ? tamanio : TAMANIO_POR_DEFECTO;
    }

    /** @param pagina página actual, desde 0 (como la piden los servicios) */
    public static Paginacion de(int pagina, int totalPaginas, long totalElementos, int tamanio, HttpServletRequest pedido) {
        int total = Math.max(1, totalPaginas);
        int actual = Math.min(Math.max(0, pagina), total - 1);
        return new Paginacion(actual + 1, total, totalElementos, tamanio,
                actual > 0 ? url(pedido, actual - 1, tamanio) : null,
                actual < total - 1 ? url(pedido, actual + 1, tamanio) : null,
                TAMANIOS.stream().map(t -> new Tamanio(t, url(pedido, 0, t), t == tamanio)).toList());
    }

    /** Para listados que el servicio devuelve completos (sin paginar): los controles sobre la lista entera. */
    public static Paginacion deLista(List<?> todos, int pagina, int tamanio, HttpServletRequest pedido) {
        int totalPaginas = (int) Math.ceil(todos.size() / (double) tamanio);
        return de(pagina, totalPaginas, todos.size(), tamanio, pedido);
    }

    /** La porción de la lista que corresponde a la página (pagina desde 0). */
    public static <T> List<T> recortar(List<T> todos, int pagina, int tamanio) {
        int totalPaginas = Math.max(1, (int) Math.ceil(todos.size() / (double) tamanio));
        int actual = Math.min(Math.max(0, pagina), totalPaginas - 1);
        int desde = Math.min(actual * tamanio, todos.size());
        return todos.subList(desde, Math.min(desde + tamanio, todos.size()));
    }

    private static String url(HttpServletRequest pedido, int pagina, int tamanio) {
        return UriComponentsBuilder.fromPath(pedido.getRequestURI())
                .query(pedido.getQueryString())
                .replaceQueryParam("pagina", pagina)
                .replaceQueryParam("tamanio", tamanio)
                .build()
                .toUriString();
    }
}

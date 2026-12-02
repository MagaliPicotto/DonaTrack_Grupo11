package com.donatrack.cliente.web;

import java.util.Set;

import org.springframework.web.util.UriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Orden de un listado por columna (fragments/orden): qué columna está activa, en qué sentido, y el link de cada
 * encabezado. Tocar la columna activa invierte el sentido; tocar otra ordena ascendente. Los links conservan la
 * búsqueda, los filtros y el tamaño de página, y vuelven a la primera página.
 *
 * @param campo     columna activa (null: el orden por defecto del listado)
 * @param direccion asc o desc
 */
public record Ordenamiento(String campo, String direccion, String ruta, String consulta) {

    /** Solo acepta campos de la lista; cualquier otro valor queda como "sin orden". */
    public static Ordenamiento de(String campo, String direccion, Set<String> permitidos, HttpServletRequest pedido) {
        String valido = campo != null && permitidos.contains(campo) ? campo : null;
        String sentido = "desc".equalsIgnoreCase(direccion) ? "desc" : "asc";
        return new Ordenamiento(valido, valido == null ? null : sentido, pedido.getRequestURI(), pedido.getQueryString());
    }

    public boolean activo(String columna) {
        return columna.equals(campo);
    }

    public String url(String columna) {
        String siguiente = activo(columna) && "asc".equals(direccion) ? "desc" : "asc";
        return UriComponentsBuilder.fromPath(ruta).query(consulta)
                .replaceQueryParam("orden", columna)
                .replaceQueryParam("direccion", siguiente)
                .replaceQueryParam("pagina", 0)
                .build().toUriString();
    }

    /** Valor de aria-sort del encabezado. */
    public String ariaSort(String columna) {
        if (!activo(columna)) {
            return "none";
        }
        return "desc".equals(direccion) ? "descending" : "ascending";
    }

    public String indicador(String columna) {
        if (!activo(columna)) {
            return "↕";
        }
        return "desc".equals(direccion) ? "↓" : "↑";
    }

    public String ayuda(String columna, String etiqueta) {
        return "Ordenar por " + etiqueta.toLowerCase() + (activo(columna) && "asc".equals(direccion) ? " (descendente)" : " (ascendente)");
    }
}

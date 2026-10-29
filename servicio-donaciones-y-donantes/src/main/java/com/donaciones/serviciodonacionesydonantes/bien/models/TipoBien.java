package com.donaciones.serviciodonacionesydonantes.bien.models;

/**
 * Tipo que llega en el alta de una donación. En la tabla {@code bien} el mismo valor
 * lo escribe Hibernate en la columna {@code tipo}, según la subclase persistida.
 */
public enum TipoBien {
    PERECEDERO,
    USABLE
}

package com.donaciones.serviciodonacionesydonantes.categoria.models;

/**
 * Dato extra que pide cada subcategoría al donar un bien (columna {@code dato_requerido} de la subcategoría):
 * fecha de vencimiento (perecederos, como los alimentos), estado nuevo o usado (como la ropa o los muebles)
 * o ninguno de los dos (como los artículos de higiene).
 */
public enum DatoRequerido {
    VENCIMIENTO,
    ESTADO,
    NINGUNO;

    /** Las subcategorías creadas antes de existir este dato: alimentos piden vencimiento y el resto, estado. */
    static DatoRequerido porDefecto(String categoria) {
        return "Alimentos".equalsIgnoreCase(categoria) ? VENCIMIENTO : ESTADO;
    }
}

package com.donatrack.cliente.web.admin;

/**
 * Estados de una donación independiente tal como los devuelve el servicio de donaciones
 * (TipoEstadoDonacion), con el texto y el tono de badge que se muestran en pantalla.
 * Mantener los mismos textos y tonos en todas las vistas (ver fragments/badge.html).
 */
public enum EstadoDonacion {

    EN_DEPOSITO("En depósito", "warning"),
    ASIGNADO("Asignada", "info"),
    LISTO_PARA_ENTREGAR("Lista para entregar", "info"),
    EN_TRASLADO("En traslado", "orange"),
    ENTREGADO("Entregada", "success"),
    ENTREGA_FALLIDA("Entrega fallida", "danger"),
    VENCIDO("Vencida", "danger");

    private final String etiqueta;
    private final String tono;

    EstadoDonacion(String etiqueta, String tono) {
        this.etiqueta = etiqueta;
        this.tono = tono;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getTono() {
        return tono;
    }

}

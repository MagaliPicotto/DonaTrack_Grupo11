package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.Map;

import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

/**
 * Orden pedido para un listado paginado (parámetros "orden" y "direccion"). Cada listado define qué campos acepta y
 * a qué expresión JPQL corresponde cada uno: nunca se arma la consulta con el texto que llega.
 */
public record OrdenListado(String campo, boolean descendente) {

    /** null si no se pidió orden. 400 si la dirección no es asc ni desc. */
    public static OrdenListado de(String campo, String direccion) {
        if (direccion != null && !direccion.equalsIgnoreCase("asc") && !direccion.equalsIgnoreCase("desc")) {
            throw new SolicitudInvalidaException("La dirección del orden es asc o desc.");
        }
        return campo == null || campo.isBlank() ? null : new OrdenListado(campo.trim(), "desc".equalsIgnoreCase(direccion));
    }

    /**
     * Cláusula " order by ..." para este orden. Los valores nulos van siempre al final. 400 si el campo no está entre
     * los permitidos.
     *
     * @param permitidos campo de la API → expresión JPQL
     * @param porDefecto orden si no se pidió ninguno (por ejemplo "s.donacion.fecha desc")
     * @param desempate  expresión única para que la paginación sea estable (por ejemplo "s.id")
     */
    public static String clausula(OrdenListado orden, Map<String, String> permitidos, String porDefecto, String desempate) {
        if (orden == null) {
            return " order by " + porDefecto + ", " + desempate;
        }
        String expresion = permitidos.get(orden.campo());
        if (expresion == null) {
            throw new SolicitudInvalidaException("No se puede ordenar por \"" + orden.campo() + "\". Opciones: "
                + String.join(", ", permitidos.keySet()) + ".");
        }
        return " order by " + expresion + (orden.descendente() ? " desc" : " asc") + " nulls last, " + desempate;
    }
}

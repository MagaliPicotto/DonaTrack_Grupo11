package com.donatrack.cliente.publico.vista;

import java.util.List;
import java.util.Map;

/**
 * Error de un campo para el resumen de errores (enlace al campo + mensaje).
 * El id del control se deriva de la ruta del campo: "direccion.calle" → "direccion-calle",
 * "representantes[0].nombre" → "representantes-0-nombre". Las vistas usan la misma regla.
 */
public record ErrorCampo(String id, String mensaje) {

    public static List<ErrorCampo> de(Map<String, String> errores) {
        return errores.entrySet().stream().map(e -> new ErrorCampo(id(e.getKey()), e.getValue())).toList();
    }

    public static String id(String ruta) {
        return ruta.replace('.', '-').replace('[', '-').replace("]", "");
    }

}

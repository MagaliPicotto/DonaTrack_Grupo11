package com.donatrack.cliente.publico.vista;

import java.io.Serializable;

/**
 * Aviso no intrusivo que se muestra después de un POST (flash attribute {@value #ATRIBUTO}).
 * {@code tipo}: exito (role=status, se cierra solo) | info (role=status, se cierra solo) | error (role=alert, queda fijo).
 */
public record Toast(String tipo, String mensaje) implements Serializable {

    public static final String ATRIBUTO = "toast";

    public static Toast exito(String mensaje) {
        return new Toast("exito", mensaje);
    }

    public static Toast info(String mensaje) {
        return new Toast("info", mensaje);
    }

    public static Toast error(String mensaje) {
        return new Toast("error", mensaje);
    }

    public boolean esError() {
        return "error".equals(tipo);
    }

}

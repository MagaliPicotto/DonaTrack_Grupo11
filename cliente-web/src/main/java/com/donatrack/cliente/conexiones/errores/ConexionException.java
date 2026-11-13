package com.donatrack.cliente.conexiones.errores;

/**
 * Falla al hablar con un servicio. {@link #getMessage()} es el texto listo para mostrar a la persona usuaria;
 * {@link #getEstado()} es el código HTTP, o 0 si no hubo respuesta (timeout, servicio caído, respuesta ilegible).
 */
public class ConexionException extends RuntimeException {

    private final String servicio;
    private final int estado;

    public ConexionException(String servicio, int estado, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.servicio = servicio;
        this.estado = estado;
    }

    public String getServicio() {
        return servicio;
    }

    public int getEstado() {
        return estado;
    }

}

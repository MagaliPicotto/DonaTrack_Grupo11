package com.donatrack.cliente.conexiones.errores;

/** Textos que ve la persona usuaria cuando falla una conexión. Es el único lugar donde se editan. */
public final class MensajesError {

    public static final String SIN_CONEXION =
            "No pudimos conectarnos con el servicio. Intentá de nuevo en unos minutos.";
    public static final String RESPUESTA_INVALIDA = "La respuesta del servicio no tiene el formato esperado.";
    public static final String ERROR_INESPERADO = "Ocurrió un error inesperado al comunicarse con el servicio.";

    private MensajesError() {
    }

    /**
     * Mensaje para un código HTTP de error. En 400, 404, 409 y 422 se prefiere el detalle que manda el backend
     * (ProblemDetail.detail) si viene; en el resto, y cuando no viene, un texto fijo por código.
     */
    public static String paraEstado(int estado, String detalleBackend) {
        return switch (estado) {
            case 400, 422 -> detalleOSino(detalleBackend, "Los datos enviados no son válidos. Revisalos e intentá de nuevo.");
            case 401 -> "Tu sesión no es válida o expiró. Iniciá sesión de nuevo.";
            case 403 -> "No tenés permiso para realizar esta acción.";
            case 404 -> detalleOSino(detalleBackend, "No encontramos lo que buscabas.");
            case 409 -> detalleOSino(detalleBackend,
                    "No se puede completar la acción porque entra en conflicto con el estado actual.");
            case 429 -> "Hay demasiadas solicitudes. Esperá un momento e intentá de nuevo.";
            case 500 -> "Ocurrió un error en el servidor. Intentá de nuevo en unos minutos.";
            case 502, 503, 504 -> "El servicio no está disponible en este momento. Intentá de nuevo en unos minutos.";
            default -> "No se pudo completar la solicitud (error " + estado + ").";
        };
    }

    public static String timeout(long segundos) {
        return "El servicio tardó más de " + segundos + " segundos en responder. Intentá de nuevo.";
    }

    public static String noConfigurado(String servicio) {
        return "El servicio de " + servicio + " no está configurado.";
    }

    private static String detalleOSino(String detalle, String textoFijo) {
        return detalle != null && !detalle.isBlank() ? detalle : textoFijo;
    }

}

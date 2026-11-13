package com.donatrack.cliente.conexiones.errores;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MensajesErrorTest {

    @Test
    void textosFijosPorCodigo() {
        assertEquals("Tu sesión no es válida o expiró. Iniciá sesión de nuevo.", MensajesError.paraEstado(401, null));
        assertEquals("No tenés permiso para realizar esta acción.", MensajesError.paraEstado(403, null));
        assertEquals("Hay demasiadas solicitudes. Esperá un momento e intentá de nuevo.", MensajesError.paraEstado(429, null));
        assertEquals("Ocurrió un error en el servidor. Intentá de nuevo en unos minutos.", MensajesError.paraEstado(500, null));
        for (int estado : new int[] {502, 503, 504}) {
            assertEquals("El servicio no está disponible en este momento. Intentá de nuevo en unos minutos.",
                    MensajesError.paraEstado(estado, null));
        }
    }

    @Test
    void usaElDetalleDelBackendEn400_404_409_422() {
        for (int estado : new int[] {400, 404, 409, 422}) {
            assertEquals("La entidad 9 no existe", MensajesError.paraEstado(estado, "La entidad 9 no existe"));
        }
    }

    @Test
    void sinDetalleUsaElTextoFijoDelCodigo() {
        assertEquals("Los datos enviados no son válidos. Revisalos e intentá de nuevo.", MensajesError.paraEstado(400, null));
        assertEquals("Los datos enviados no son válidos. Revisalos e intentá de nuevo.", MensajesError.paraEstado(422, "  "));
        assertEquals("No encontramos lo que buscabas.", MensajesError.paraEstado(404, null));
        assertEquals("No se puede completar la acción porque entra en conflicto con el estado actual.",
                MensajesError.paraEstado(409, ""));
    }

    @Test
    void otrosCodigosLlevanElNumero() {
        assertEquals("No se pudo completar la solicitud (error 418).", MensajesError.paraEstado(418, null));
        assertEquals("No se pudo completar la solicitud (error 507).", MensajesError.paraEstado(507, null));
    }

    @Test
    void mensajesSinCodigoHttp() {
        assertEquals("El servicio tardó más de 30 segundos en responder. Intentá de nuevo.", MensajesError.timeout(30));
        assertEquals("El servicio de autenticación no está configurado.", MensajesError.noConfigurado("autenticación"));
        assertEquals("No pudimos conectarnos con el servicio. Intentá de nuevo en unos minutos.", MensajesError.SIN_CONEXION);
        assertEquals("La respuesta del servicio no tiene el formato esperado.", MensajesError.RESPUESTA_INVALIDA);
        assertEquals("Ocurrió un error inesperado al comunicarse con el servicio.", MensajesError.ERROR_INESPERADO);
    }

}

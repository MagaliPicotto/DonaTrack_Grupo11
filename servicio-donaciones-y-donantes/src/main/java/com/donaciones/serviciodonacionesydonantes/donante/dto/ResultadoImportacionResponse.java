package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donante.services.ResultadoImportacion;

/**
 * Resumen de una importación de donantes. yaExistian: mismo email que un donante registrado (se actualizan sus
 * datos). omitidos: el documento ya lo tiene otra persona. detalle: "Fila N: motivo" de omitidos y errores.
 */
public record ResultadoImportacionResponse(
    int filasLeidas,
    int agregados,
    int yaExistian,
    int omitidos,
    int conError,
    List<String> detalle,
    String mensaje
) {

    public static ResultadoImportacionResponse de(ResultadoImportacion resultado) {
        return new ResultadoImportacionResponse(resultado.getFilasLeidas(), resultado.getAgregados(),
            resultado.getExistentes(), resultado.getOmitidos(), resultado.getConError(), resultado.getDetalle(),
            "Los usuarios de quienes no tenían se generan en segundo plano y les llega su contraseña por mail.");
    }
}

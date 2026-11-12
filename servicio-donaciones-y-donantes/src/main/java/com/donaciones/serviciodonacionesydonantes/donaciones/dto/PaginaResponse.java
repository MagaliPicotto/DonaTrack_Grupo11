package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Página de resultados. pagina empieza en 0. */
public record PaginaResponse<T>(
    List<T> contenido,
    int pagina,
    int tamanio,
    long totalElementos,
    int totalPaginas
) {

    public static final int TAMANIO_MAXIMO = 100;

    public static <T> PaginaResponse<T> de(List<T> contenido, int pagina, int tamanio, long totalElementos) {
        int totalPaginas = (int) Math.ceil((double) totalElementos / tamanio);
        return new PaginaResponse<>(contenido, pagina, tamanio, totalElementos, totalPaginas);
    }

    /** 400 si la página es negativa o el tamaño no está entre 1 y TAMANIO_MAXIMO. */
    public static void validar(int pagina, int tamanio) {
        if (pagina < 0 || tamanio < 1 || tamanio > TAMANIO_MAXIMO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "pagina debe ser >= 0 y tamanio entre 1 y " + TAMANIO_MAXIMO + ".");
        }
    }
}

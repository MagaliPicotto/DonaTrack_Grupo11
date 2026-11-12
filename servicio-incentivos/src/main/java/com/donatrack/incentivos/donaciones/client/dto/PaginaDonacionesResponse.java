package com.donatrack.incentivos.donaciones.client.dto;

import java.util.List;

/** Página de GET /donaciones-independientes del servicio de donaciones (pagina empieza en 0). */
public record PaginaDonacionesResponse(
    List<DonacionHistorialItem> contenido,
    int pagina,
    int tamanio,
    long totalElementos,
    int totalPaginas
) {
}

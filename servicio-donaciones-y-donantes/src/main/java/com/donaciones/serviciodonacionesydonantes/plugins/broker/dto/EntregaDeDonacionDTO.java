package com.donaciones.serviciodonacionesydonantes.plugins.broker.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Resumen de una entrega de logística (GET /entregas?estado= del broker). idsDonaciones son todas las donaciones
 * de la entrega (van a la misma entidad); patenteCamion es null si todavía no se enrutó.
 */
public record EntregaDeDonacionDTO(
    String idEntrega,
    String estadoActual,
    LocalDate fechaEntrega,
    List<UUID> idsDonaciones,
    List<String> fotos,
    String patenteCamion
) {
}

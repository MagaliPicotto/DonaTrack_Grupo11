package com.donaciones.serviciodonacionesydonantes.plugins.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Entrega de logística que lleva una donación (GET /entregas/por-donacion/{id} del broker).
 * idsDonaciones son todas las donaciones de esa entrega; patenteCamion es null si todavía no se enrutó.
 * direccion, latitud y longitud son las del destino de la entrega.
 */
public record EntregaDeDonacionDTO(
    String idEntrega,
    String estado,
    String patenteCamion,
    LocalDate fechaRuta,
    List<UUID> idsDonaciones,
    String direccion,
    Double latitud,
    Double longitud
) {
}

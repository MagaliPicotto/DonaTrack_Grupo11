package com.donatrack.cliente.publico.api.dto;

import java.time.LocalDate;

/** Foto de recepción de una entrega (hoy el backend solo expone GET /fotos/recepcion/{nombre}). */
public record FotoEntrega(String urlFoto, String textoAlternativo, String bien, Float cantidad, String unidad,
                          String razonSocialEntidad, LocalDate fecha) {
}

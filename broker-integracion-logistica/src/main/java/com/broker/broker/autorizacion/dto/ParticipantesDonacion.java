package com.broker.broker.autorizacion.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Lo que interesa de la respuesta de donaciones GET /donaciones-independientes/{id}: donante y entidad asignada. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ParticipantesDonacion(UUID idDonacion, UUID idDonante, UUID idEntidad) {
}

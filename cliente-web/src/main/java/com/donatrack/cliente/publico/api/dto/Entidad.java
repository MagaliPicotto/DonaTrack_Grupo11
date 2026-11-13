package com.donatrack.cliente.publico.api.dto;

import java.util.List;
import java.util.UUID;

/** EntidadResponse (donaciones: GET /entidades y GET /entidades/{id}). */
public record Entidad(UUID id, String razonSocial, String tipoJuridico, String rubro, Documento documento,
                      Direccion direccion, List<Contacto> contactos, long necesidadesVigentes, long donacionesRecibidas) {
}

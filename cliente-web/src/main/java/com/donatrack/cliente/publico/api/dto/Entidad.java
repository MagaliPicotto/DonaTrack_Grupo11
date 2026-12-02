package com.donatrack.cliente.publico.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * EntidadResponse (donaciones: GET /entidades y GET /entidades/{id}). fechaUltimaEntrega: la última vez que recibió
 * una donación (null si nunca, o si donaciones es una versión anterior que no la manda).
 */
public record Entidad(UUID id, String razonSocial, String tipoJuridico, String rubro, Documento documento,
                      Direccion direccion, List<Contacto> contactos, long necesidadesVigentes, long donacionesRecibidas,
                      java.time.LocalDate fechaUltimaEntrega) {

    public Entidad(UUID id, String razonSocial, String tipoJuridico, String rubro, Documento documento,
                   Direccion direccion, List<Contacto> contactos, long necesidadesVigentes, long donacionesRecibidas) {
        this(id, razonSocial, tipoJuridico, rubro, documento, direccion, contactos, necesidadesVigentes,
                donacionesRecibidas, null);
    }
}

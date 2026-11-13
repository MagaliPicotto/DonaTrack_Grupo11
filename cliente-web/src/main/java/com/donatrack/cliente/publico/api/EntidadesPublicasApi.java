package com.donatrack.cliente.publico.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donatrack.cliente.publico.api.dto.Entidad;
import com.donatrack.cliente.publico.api.dto.Necesidad;

/** Catálogo público de entidades beneficiarias. */
public interface EntidadesPublicasApi {

    /** donaciones: GET /entidades. {@code texto} filtra por razón social o ciudad; null o vacío devuelve todas. */
    List<Entidad> listar(String texto);

    /** donaciones: GET /entidades/{id} */
    Optional<Entidad> buscar(UUID id);

    /** donaciones: GET /entidades/{id}/necesidades (solo activas y no satisfechas). */
    List<Necesidad> necesidadesVigentes(UUID idEntidad);

}

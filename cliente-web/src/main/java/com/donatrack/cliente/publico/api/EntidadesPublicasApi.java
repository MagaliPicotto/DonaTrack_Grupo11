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

    /** Una página del catálogo (pagina desde 0). */
    default Resultado listar(String texto, int pagina, int tamanio) {
        List<Entidad> todas = listar(texto);
        int totalPaginas = Math.max(1, (int) Math.ceil(todas.size() / (double) tamanio));
        int desde = Math.min(Math.max(0, pagina) * tamanio, todas.size());
        return new Resultado(todas.subList(desde, Math.min(desde + tamanio, todas.size())), totalPaginas, todas.size());
    }

    /** Una página del catálogo con sus totales. */
    record Resultado(List<Entidad> contenido, int totalPaginas, long totalElementos) {
    }

    /** donaciones: GET /entidades/{id} */
    Optional<Entidad> buscar(UUID id);

    /** donaciones: GET /entidades/{id}/necesidades (solo activas y no satisfechas). */
    List<Necesidad> necesidadesVigentes(UUID idEntidad);

}

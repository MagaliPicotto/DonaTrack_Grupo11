package com.donatrack.cliente.publico.api.rest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.AvisosConexion;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.publico.api.EntidadesPublicasApi;
import com.donatrack.cliente.publico.api.dto.Entidad;
import com.donatrack.cliente.publico.api.dto.Necesidad;

/**
 * EntidadesPublicasApi contra donaciones: GET /entidades (paginado, filtro q),
 * GET /entidades/{id} y GET /entidades/{id}/necesidades?activa=true&satisfecha=false. Los tres son públicos.
 * Una entidad inexistente (404) es Optional vacío, sin aviso; el resto de las fallas salen como ConexionException.
 */
@Component
public class EntidadesPublicasApiRest implements EntidadesPublicasApi {

    static final int TAMANIO_PAGINA = 100;

    private final ConexionDonaciones donaciones;

    public EntidadesPublicasApiRest(ConexionDonaciones donaciones) {
        this.donaciones = donaciones;
    }

    @Override
    public List<Entidad> listar(String texto) {
        List<Entidad> todas = new ArrayList<>();
        int pagina = 0;
        Pagina actual;
        do {
            Map<String, String> consulta = new LinkedHashMap<>();
            if (texto != null && !texto.isBlank()) {
                consulta.put("q", texto.trim());
            }
            consulta.put("pagina", String.valueOf(pagina));
            consulta.put("tamanio", String.valueOf(TAMANIO_PAGINA));
            actual = donaciones.getRequest("/entidades", consulta, Pagina.class);
            if (actual == null || actual.contenido() == null) {
                break;
            }
            todas.addAll(actual.contenido());
            pagina++;
        } while (pagina < actual.totalPaginas());
        return todas;
    }

    @Override
    public Resultado listar(String texto, int pagina, int tamanio) {
        Map<String, String> consulta = new LinkedHashMap<>();
        if (texto != null && !texto.isBlank()) {
            consulta.put("q", texto.trim());
        }
        consulta.put("pagina", String.valueOf(Math.max(0, pagina)));
        consulta.put("tamanio", String.valueOf(tamanio));
        Pagina respuesta = donaciones.getRequest("/entidades", consulta, Pagina.class);
        if (respuesta == null || respuesta.contenido() == null) {
            return new Resultado(List.of(), 1, 0);
        }
        return new Resultado(respuesta.contenido(), Math.max(1, respuesta.totalPaginas()), respuesta.totalElementos());
    }

    @Override
    public Optional<Entidad> buscar(UUID id) {
        try {
            return Optional.ofNullable(donaciones.sinAviso().getRequest("/entidades/" + id, null, Entidad.class));
        } catch (ConexionException e) {
            if (e.getEstado() == 404) {
                return Optional.empty();
            }
            AvisosConexion.agregar(e.getMessage());
            throw e;
        }
    }

    @Override
    public List<Necesidad> necesidadesVigentes(UUID idEntidad) {
        Map<String, String> consulta = new LinkedHashMap<>();
        consulta.put("activa", "true");
        consulta.put("satisfecha", "false");
        Necesidad[] necesidades = donaciones.getRequest("/entidades/" + idEntidad + "/necesidades", consulta,
                Necesidad[].class);
        return necesidades == null ? List.of() : List.of(necesidades);
    }

    /** PaginaResponse de entidades (solo lo que usa el front). */
    record Pagina(List<Entidad> contenido, int totalPaginas, long totalElementos) {
    }

}

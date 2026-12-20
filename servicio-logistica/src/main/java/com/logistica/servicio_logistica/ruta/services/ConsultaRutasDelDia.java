package com.logistica.servicio_logistica.ruta.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.camion.dto.UbicacionCamionDto;
import com.logistica.servicio_logistica.camion.services.GestorUbicacionCamion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.dto.RutaDelDiaDto;
import com.logistica.servicio_logistica.ruta.models.Ruta;

/**
 * Todas las rutas de una fecha, ya armadas (ubicación del camión y paradas con dirección, estado y donaciones).
 * Hace dos consultas a la base: las rutas del día y todas sus entregas juntas. Antes, el front tenía que pedir la
 * ruta, las entregas y la ubicación camión por camión.
 */
@Service
public class ConsultaRutasDelDia {

    private final GestorRuta gestorRuta;
    private final GestorEntregas gestorEntregas;
    private final GestorUbicacionCamion gestorUbicacion;

    public ConsultaRutasDelDia(GestorRuta gestorRuta, GestorEntregas gestorEntregas,
            GestorUbicacionCamion gestorUbicacion) {
        this.gestorRuta = gestorRuta;
        this.gestorEntregas = gestorEntregas;
        this.gestorUbicacion = gestorUbicacion;
    }

    /** Ordenadas por patente. Una ruta sin entregas viene con la lista de paradas vacía y el camión en el depósito. */
    public List<RutaDelDiaDto> rutasDelDia(LocalDate fecha) {
        List<Ruta> rutas = gestorRuta.obtenerDelDia(fecha);
        List<String> ids = rutas.stream()
            .flatMap(r -> r.getIdsEntregas() == null ? java.util.stream.Stream.empty() : r.getIdsEntregas().stream())
            .distinct()
            .toList();
        Map<String, Entrega> entregas = gestorEntregas.buscarPorIds(ids).stream()
            .collect(Collectors.toMap(Entrega::getId, Function.identity(), (a, b) -> a));

        return rutas.stream()
            .sorted(Comparator.comparing(Ruta::getPatenteCamion, Comparator.nullsLast(Comparator.naturalOrder())))
            .map(ruta -> armar(ruta, entregas))
            .toList();
    }

    /** La ruta de un camión ya armada (hoja de ruta del chofer); null si no tiene ruta esa fecha. */
    public RutaDelDiaDto rutaDe(String patente, LocalDate fecha) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);
        if (ruta == null) {
            return null;
        }
        List<String> ids = ruta.getIdsEntregas() == null ? List.of() : ruta.getIdsEntregas();
        Map<String, Entrega> entregas = gestorEntregas.buscarPorIds(ids).stream()
            .collect(Collectors.toMap(Entrega::getId, Function.identity(), (a, b) -> a));
        return armar(ruta, entregas);
    }

    private RutaDelDiaDto armar(Ruta ruta, Map<String, Entrega> entregas) {
        List<String> ids = ruta.getIdsEntregas() == null ? List.of() : ruta.getIdsEntregas();
        List<Entrega> enOrden = new ArrayList<>();
        List<RutaDelDiaDto.Parada> paradas = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            Entrega entrega = entregas.get(ids.get(i));
            enOrden.add(entrega);
            paradas.add(parada(i + 1, ids.get(i), entrega));
        }
        UbicacionCamionDto ubicacion = gestorUbicacion.ubicarEn(ruta, enOrden);
        return new RutaDelDiaDto(ruta.getPatenteCamion(), ruta.getFecha(), ubicacion.latitud(), ubicacion.longitud(),
            paradas, ruta.getIdChofer(), ruta.getFechaInicio(), Math.min(ruta.getProximaEntrega(), ids.size()),
            ruta.getFechaFin());
    }

    private static RutaDelDiaDto.Parada parada(int orden, String idEntrega, Entrega entrega) {
        if (entrega == null) {
            return new RutaDelDiaDto.Parada(orden, idEntrega, null, null, List.of());
        }
        List<java.util.UUID> donaciones = entrega.getCarga() == null ? List.of()
            : entrega.getCarga().stream().map(DonacionAsignada::getId).toList();
        return new RutaDelDiaDto.Parada(orden, idEntrega, entrega.getDireccionEntrega(),
            entrega.getEstadoActual() == null ? null : entrega.getEstadoActual().name(), donaciones);
    }
}

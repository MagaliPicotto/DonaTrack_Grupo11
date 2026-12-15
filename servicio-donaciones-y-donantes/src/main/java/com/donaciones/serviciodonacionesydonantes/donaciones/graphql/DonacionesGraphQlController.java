package com.donaciones.serviciodonacionesydonantes.donaciones.graphql;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.AlcanceDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponseMapper;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.EstadoHistorialResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.PaginaResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.graphql.NodosDonacion.AsignacionNodo;
import com.donaciones.serviciodonacionesydonantes.donaciones.graphql.NodosDonacion.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.graphql.NodosDonacion.PaginaDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;

import graphql.schema.DataFetchingFieldSelectionSet;

/**
 * Búsquedas de donaciones por GraphQL (POST /api/graphql). Usa el mismo filtro que GET /donaciones-independientes,
 * pero cada consulta extra corre solo si la query pide sus campos: el conteo (totalElementos/totalPaginas), la
 * asignación (una consulta para toda la página) y el historial (ídem).
 */
@Controller
public class DonacionesGraphQlController {

    private final GestorDonaciones gestorDonaciones;
    private final GestorAsignacion gestorAsignacion;
    private final DonacionResponseMapper mapper;
    private final AlcanceDonaciones alcanceDonaciones;

    public DonacionesGraphQlController(GestorDonaciones gestorDonaciones, GestorAsignacion gestorAsignacion,
            DonacionResponseMapper mapper, AlcanceDonaciones alcanceDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
        this.gestorAsignacion = gestorAsignacion;
        this.mapper = mapper;
        this.alcanceDonaciones = alcanceDonaciones;
    }

    @QueryMapping
    public PaginaDonaciones donaciones(@Argument EntradasDonacion.Filtro filtro, @Argument EntradasDonacion.Orden orden,
            @Argument int pagina, @Argument int tamanio, DataFetchingFieldSelectionSet seleccion) {
        PaginaResponse.validar(pagina, tamanio);
        AlcanceDonaciones.Alcance alcance = alcanceDonaciones.actual();
        FiltroDonaciones filtroPermitido = alcance.acotar(EntradasDonacion.Filtro.aFiltro(filtro, orden));
        boolean conDetalle = alcance.veTodo(filtroPermitido);

        List<Donacion> contenido = gestorDonaciones.buscarDonacionesIndependientes(filtroPermitido, pagina, tamanio)
            .stream()
            .map(donacion -> Donacion.de(mapper.sinAsignacion(donacion), conDetalle))
            .toList();

        if (!seleccion.contains("totalElementos") && !seleccion.contains("totalPaginas")) {
            return new PaginaDonaciones(contenido, pagina, tamanio, null, null);
        }
        long total = gestorDonaciones.contarDonacionesIndependientes(filtroPermitido);
        return new PaginaDonaciones(contenido, pagina, tamanio, total, (int) Math.ceil((double) total / tamanio));
    }

    /** null si no existe o si no es entregada y quien consulta no es admin, servicio, su donante ni su entidad. */
    @QueryMapping
    public Donacion donacion(@Argument UUID id) {
        Optional<DonacionIndependiente> encontrada = gestorDonaciones.buscarDonacionIndependienteSiExiste(id);
        if (encontrada.isEmpty()) {
            return null;
        }
        DonacionResponse respuesta = mapper.sinAsignacion(encontrada.get());
        AlcanceDonaciones.Alcance alcance = alcanceDonaciones.actual();
        // La asignación solo hace falta para saber si quien consulta es la entidad asignada.
        UUID idEntidadAsignada = alcance.idEntidad() == null ? null
            : gestorAsignacion.buscarRealizada(id).map(asignacion -> asignacion.getEntidad().getId()).orElse(null);
        boolean participa = alcance.participa(respuesta.idDonante(), idEntidadAsignada);
        if (!participa && !TipoEstadoDonacion.ENTREGADO.name().equals(respuesta.estado())) {
            return null;
        }
        return Donacion.de(respuesta, participa);
    }

    /**
     * Asignación de todas las donaciones de la respuesta, en una sola consulta. Se devuelve un Map (y no una List)
     * porque una donación sin asignación es null, y los lotes no admiten elementos null: la que no está queda null.
     */
    @BatchMapping(typeName = "Donacion")
    public Map<Donacion, AsignacionNodo> asignacion(List<Donacion> donaciones) {
        Map<UUID, Asignacion> asignaciones = gestorAsignacion.buscarRealizadas(
            donaciones.stream().map(Donacion::id).toList());
        Map<Donacion, AsignacionNodo> porDonacion = new HashMap<>();
        for (Donacion donacion : donaciones) {
            AsignacionNodo asignacion = AsignacionNodo.de(asignaciones.get(donacion.id()));
            if (asignacion != null) {
                porDonacion.put(donacion, asignacion);
            }
        }
        return porDonacion;
    }

    /**
     * Historial de las donaciones que quien consulta puede ver en detalle, en una sola consulta. Las demás no están
     * en el Map, así que su historial queda null.
     */
    @BatchMapping(typeName = "Donacion")
    public Map<Donacion, List<EstadoHistorialResponse>> historial(List<Donacion> donaciones) {
        List<Donacion> conDetalle = donaciones.stream().filter(Donacion::conDetalle).toList();
        if (conDetalle.isEmpty()) {
            return Map.of();
        }
        Map<UUID, List<EstadoDonacion>> historiales = gestorDonaciones.historialesDeEstados(
            conDetalle.stream().map(Donacion::id).toList());
        Map<Donacion, List<EstadoHistorialResponse>> porDonacion = new HashMap<>();
        for (Donacion donacion : conDetalle) {
            porDonacion.put(donacion, historiales.getOrDefault(donacion.id(), List.of()).stream()
                .map(EstadoHistorialResponse::de)
                .toList());
        }
        return porDonacion;
    }
}

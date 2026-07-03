package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.GestorDonantes;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.ClienteServicioLogistica;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.DireccionLogisticaDto;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.DonacionAsignadaLogisticaDto;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.EntregaLogisticaDto;

@Service
public class GestorDonaciones {

    private final GestorDonantes gestorDonantes;
    private final ClienteServicioLogistica servicioLogistica;
    private final GestorAsignacion gestorAsignacion;
    private final List<DonacionIndependiente> donaciones;

    public GestorDonaciones(
        GestorDonantes gestorDonantes,
        ClienteServicioLogistica servicioLogistica,
        @Lazy GestorAsignacion gestorAsignacion
    ) {
        this.gestorDonantes = gestorDonantes;
        this.servicioLogistica = servicioLogistica;
        this.gestorAsignacion = gestorAsignacion;
        this.donaciones = new ArrayList<>();
    }

    public Donacion crearDonacion(Integer idDonante, Donacion donacion) {
        Donante donante = gestorDonantes.buscarPorId(idDonante);

        donacion.setDonante(donante);
        donacion.segmentar();
        donante.agregarDonacion(donacion);

        for (DonacionIndependiente donacionIndependiente : donacion.getSegmentaciones()) {
            donacionIndependiente.setId(donaciones.size() + 1);
            donaciones.add(donacionIndependiente);
        }

        return donacion;
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientes(
        Integer idDonante,
        LocalDate fechaDesde,
        LocalDate fechaHasta
    ) {
        return donaciones.stream()
            .filter(donacionIndependiente -> perteneceAlDonante(donacionIndependiente, idDonante))
            .filter(donacionIndependiente -> fechaDentroDeRango(
                donacionIndependiente.getFecha(),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientesPorDia(LocalDate fechaDesde, LocalDate fechaHasta) {
        return donaciones.stream()
            .filter(donacionIndependiente -> fechaDentroDeRango(
                obtenerFechaAsignacion(donacionIndependiente.getId()),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientesPersona(
        TipoDocumento tipoDocumento,
        String documento,
        LocalDate fechaDesde,
        LocalDate fechaHasta
    ) {
        return donaciones.stream()
            .filter(donacionIndependiente -> perteneceALaPersona(donacionIndependiente, tipoDocumento, documento))
            .filter(donacionIndependiente -> fechaDentroDeRango(
                donacionIndependiente.getFecha(),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }

    public DonacionIndependiente buscarDonacionIndependiente(Integer idDonacion) {
        return donaciones.stream()
            .filter(donacionIndependiente -> Objects.equals(donacionIndependiente.getId(), idDonacion))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No existe la donacion independiente con id " + idDonacion));
    }

    public List<DonacionIndependiente> getDonaciones() {
        return donaciones;
    }

    public List<DonacionIndependiente> obtenerDonacionesPorEstado(TipoEstadoDonacion estado) {
        return donaciones.stream()
            .filter(donacion -> donacion.getEstado() == estado)
            .toList();
    }

    public List<DonacionIndependiente> obtenerDonacionesPorEstados(List<TipoEstadoDonacion> estados) {
        return donaciones.stream()
            .filter(donacion -> estados.contains(donacion.getEstado()))
            .toList();
    }

    public void actualizarEstadoDesdeEntrega(EntregaLogisticaDto entrega) {
        if (entrega.getIdDonacion() == null || entrega.getEstadoActual() == null) {
            return;
        }

        DonacionIndependiente donacion = buscarDonacionIndependiente(entrega.getIdDonacion().intValue());
        TipoEstadoDonacion estadoActualizado = mapearEstadoEntrega(entrega.getEstadoActual());

        if (estadoActualizado != null && estadoActualizado != donacion.getEstado()) {
            donacion.cambiarEstado(new EstadoDonacion(LocalDate.now(), estadoActualizado));
        }
    }

    @Scheduled(cron = "${app.logistica.envio.cron}")
    public void compartirDonacionesAsignadasConLogistica() {
        List<DonacionIndependiente> donacionesAsignadas = obtenerDonacionesPorEstado(TipoEstadoDonacion.ASIGNADO);
        List<DonacionAsignadaLogisticaDto> payloads = new ArrayList<>();
        List<DonacionIndependiente> donacionesAEnviar = new ArrayList<>();

        for (DonacionIndependiente donacion : donacionesAsignadas) {
            Asignacion asignacion = gestorAsignacion.buscarAsignacionPorDonacion(donacion.getId())
                .orElse(null);
            if (asignacion == null) {
                continue;
            }

            DonacionAsignadaLogisticaDto payload = construirDonacionAsignada(donacion, asignacion);
            if (payload == null) {
                continue;
            }

            payloads.add(payload);
            donacionesAEnviar.add(donacion);
        }

        if (payloads.isEmpty()) {
            return;
        }

        servicioLogistica.compartirDonacionesAsignadas(payloads);

        for (DonacionIndependiente donacion : donacionesAEnviar) {
            donacion.cambiarEstado(new EstadoDonacion(LocalDate.now(), TipoEstadoDonacion.LISTO_PARA_ENTREGAR));
        }
    }

    @Scheduled(cron = "${app.logistica.sincronizacion.cron}")
    public void actualizarEstadosDesdeLogistica() {
        List<TipoEstadoDonacion> estadosEnSeguimiento = List.of(
            TipoEstadoDonacion.LISTO_PARA_ENTREGAR,
            TipoEstadoDonacion.EN_TRASLADO
        );

        List<DonacionIndependiente> donacionesEnSeguimiento = obtenerDonacionesPorEstados(estadosEnSeguimiento);
        if (donacionesEnSeguimiento.isEmpty()) {
            return;
        }

        List<Long> idsDonaciones = donacionesEnSeguimiento.stream()
            .map(donacion -> donacion.getId().longValue())
            .toList();

        List<EntregaLogisticaDto> entregas = servicioLogistica.obtenerEstadoEntrega(idsDonaciones);
        for (EntregaLogisticaDto entrega : entregas) {
            gestorAsignacion.confirmarRecepcion(entrega);
        }
    }

    private DonacionAsignadaLogisticaDto construirDonacionAsignada(
        DonacionIndependiente donacion,
        Asignacion asignacion
    ) {
        Direccion direccion = asignacion.getEntidad().getPersonaJuridica().getDireccion();
        if (direccion == null) {
            return null;
        }

        int cantidad = Math.max(1, Math.round(donacion.cantidadTotal()));

        return new DonacionAsignadaLogisticaDto(
            donacion.getId().longValue(),
            cantidad,
            1,
            cantidad,
            new DireccionLogisticaDto(
                direccion.getCalle(),
                direccion.getNumero(),
                direccion.getCiudad(),
                direccion.getProvincia(),
                direccion.getPais(),
                direccion.getDepartamento(),
                direccion.getCodigoPostal()
            )
        );
    }

    private TipoEstadoDonacion mapearEstadoEntrega(String estadoEntrega) {
        return switch (estadoEntrega) {
            case "PENDIENTE" -> TipoEstadoDonacion.LISTO_PARA_ENTREGAR;
            case "EN_TRASLADO" -> TipoEstadoDonacion.EN_TRASLADO;
            case "ENTREGADA" -> TipoEstadoDonacion.ENTREGADO;
            case "NO_RECIBIDA" -> TipoEstadoDonacion.ENTREGA_FALLIDA;
            default -> null;
        };
    }

    public LocalDate obtenerFechaAsignacion(Integer idDonacionIndependiente) {
        return gestorAsignacion.buscarAsignacionPorDonacion(idDonacionIndependiente)
            .map(asignacion -> asignacion.getFecha().toLocalDate())
            .orElse(null);
    }

    private boolean perteneceAlDonante(DonacionIndependiente donacionIndependiente, Integer idDonante) {
        return Objects.equals(donacionIndependiente.getDonacion().getDonante().getId(), idDonante);
    }

    private boolean perteneceALaPersona(
        DonacionIndependiente donacionIndependiente,
        TipoDocumento tipoDocumento,
        String documento
    ) {
        Persona persona = obtenerPersonaReferencia(donacionIndependiente);
        if (persona == null || persona.getDocumento() == null) {
            return false;
        }

        return persona.getDocumento().getTipo() == tipoDocumento
            && persona.getDocumento().getDetalle().equalsIgnoreCase(documento);
    }

    private Persona obtenerPersonaReferencia(DonacionIndependiente donacionIndependiente) {
        Persona personaDonante = donacionIndependiente.getDonacion().getDonante().getPersona();

        if (personaDonante instanceof PersonaHumana) {
            return personaDonante;
        }

        if (personaDonante instanceof PersonaJuridica) {
            return donacionIndependiente.getDonacion().getRepresentante();
        }

        return null;
    }

    private boolean fechaDentroDeRango(LocalDate fecha, LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde == null && fechaHasta == null) {
            return true;
        }

        if (fecha == null) {
            return false;
        }

        boolean cumpleDesde = fechaDesde == null || !fecha.isBefore(fechaDesde);
        boolean cumpleHasta = fechaHasta == null || !fecha.isAfter(fechaHasta);

        return cumpleDesde && cumpleHasta;
    }
}

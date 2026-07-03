package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.OpcionEntidad;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Prioridad;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.EntregaLogisticaDto;

@Service
public class GestorAsignacion {
    private List<AsignacionesPosibles> asignacionesPosibles;
    private List<Asignacion> asignacionesRealizadas;
    private final NotificacionClient notificador;
    private List<AlgoritmoAsignacion> algoritmos;
    private final GestorDonaciones gestorDonaciones;
    private final GestorEntidadesBeneficiarias gestorEntidades;

    public GestorAsignacion(
        GestorDonaciones gestorDonaciones,
        GestorEntidadesBeneficiarias gestorEntidades,
        NotificacionClient notificador
    ) {
        this.asignacionesPosibles = new ArrayList<>();
        this.asignacionesRealizadas = new ArrayList<>();
        this.notificador = notificador;
        this.gestorDonaciones = gestorDonaciones;
        this.gestorEntidades = gestorEntidades;

        this.algoritmos = new ArrayList<>();
        this.algoritmos.add(new Prioridad(this));
        this.algoritmos.add(new CompatibilidadSemantica());
    }

    public void agregarAsignacionesPosibles(AsignacionesPosibles asignacionPosible) {
        this.asignacionesPosibles.add(asignacionPosible);
    }

    public void generarAsignacionesPosibles() {
        LocalDate fechaAyer = LocalDate.now().minusDays(1);

        List<DonacionIndependiente> donacionesUltDia = gestorDonaciones.getDonaciones().stream()
            .filter(donacion -> fechaAyer.equals(donacion.getFecha()))
            .toList();

        for (DonacionIndependiente donacion : donacionesUltDia) {
            agregarAsignacionesPosibles(new AsignacionesPosibles(
                donacion,
                algoritmos,
                gestorEntidades,
                this.asignacionesPosibles.size() + 1
            ));
        }
    }

    public void asignarDonacion(
        DonacionIndependiente donacion,
        EntidadBeneficiaria entidadBeneficiaria,
        Necesidad necesidad
    ) {
        if (donacion == null || entidadBeneficiaria == null || necesidad == null) {
            throw new IllegalArgumentException("La asignacion requiere donacion, entidad beneficiaria y necesidad");
        }

        if (donacion.asignado()) {
            throw new IllegalStateException("La donacion independiente ya fue asignada");
        }

        Asignacion nuevaAsignacion = new Asignacion(donacion, entidadBeneficiaria, necesidad);
        donacion.cambiarEstado(new EstadoDonacion(LocalDate.now(), TipoEstadoDonacion.ASIGNADO));
        necesidad.agregarAsignacion(nuevaAsignacion);
        this.asignacionesRealizadas.add(nuevaAsignacion);

        String subcategoria = donacion.getCriterio().getSubcategoria().getNombre();
        String mensajeEntidad = "Se ha asignado una donacion de " + subcategoria + " a su entidad.";
        String mensajeDonante = "Su donacion de " + subcategoria + " ha sido asignada a "
            + entidadBeneficiaria.getPersonaJuridica().getRazonSocial() + ".";

        notificarAsignacion(entidadBeneficiaria.getPersonaJuridica().obtenerContactoPredeterminado(), mensajeEntidad);
        notificarAsignacion(donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado(), mensajeDonante);
    }

    public void asignarDonacion(int idAsigPos, int indexEntidad) {
        AsignacionesPosibles seleccionado = this.asignacionesPosibles.stream()
            .filter(a -> a.getId() == idAsigPos)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No se encontro la asignacion con el ID proporcionado."));

        OpcionEntidad opcion = seleccionado.obtenerOpcionEntidad(indexEntidad);
        asignarDonacion(seleccionado.getDonacion(), opcion.getEntidad(), opcion.getNecesidad());
    }

    private void notificarAsignacion(Contacto contacto, String mensaje) {
        this.notificador.enviarNotificacion(contacto, mensaje);
    }

    public void confirmarRecepcion(EntregaLogisticaDto entrega) {
        gestorDonaciones.actualizarEstadoDesdeEntrega(entrega);
    }

    public List<AsignacionesPosibles> obtenerAsignacionesPosiblesDonacion(String documento) {
        return this.asignacionesPosibles.stream()
            .filter(a -> perteneceAlDocumento(a.getDonacion(), documento))
            .toList();
    }

    public List<AsignacionesPosibles> obtenerAsignacionesPosiblesDonacion(Integer idDonante) {
        return this.asignacionesPosibles.stream()
            .filter(a -> Objects.equals(a.getDonacion().getDonacion().getDonante().getId(), idDonante))
            .toList();
    }

    public List<AlgoritmoAsignacion> getAlgoritmos() {
        return algoritmos;
    }

    public void agregarAlgoritmo(AlgoritmoAsignacion algoritmo) {
        this.algoritmos.add(algoritmo);
    }

    public void cargarFotos() {
        // TODO: implementar logica
    }

    public int obtenerCantDonaciones(EntidadBeneficiaria entidad, Integer mesesAtras) {
        final LocalDateTime fechaLimite = mesesAtras != null
            ? LocalDateTime.now().minusMonths(mesesAtras)
            : null;

        return (int) asignacionesRealizadas.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad)
                && (fechaLimite == null || asignacion.getFecha().isAfter(fechaLimite)))
            .count();
    }

    public List<AsignacionesPosibles> getAsignacionesPosibles() {
        return this.asignacionesPosibles;
    }

    public void setAsignacionesPosibles(List<AsignacionesPosibles> asignacionesPosibles) {
        this.asignacionesPosibles = asignacionesPosibles;
    }

    public List<Asignacion> getAsignacionesRealizadas() {
        return this.asignacionesRealizadas;
    }

    public Optional<Asignacion> buscarAsignacionPorDonacion(Integer idDonacion) {
        return this.asignacionesRealizadas.stream()
            .filter(asignacion -> Objects.equals(asignacion.getDonacion().getId(), idDonacion))
            .findFirst();
    }

    public void setAsignacionesRealizadas(List<Asignacion> asignacionesRealizadas) {
        this.asignacionesRealizadas = asignacionesRealizadas;
    }

    public void setAlgoritmos(List<AlgoritmoAsignacion> algoritmos) {
        this.algoritmos = algoritmos;
    }

    private boolean perteneceAlDocumento(DonacionIndependiente donacionIndependiente, String documento) {
        Donante donante = donacionIndependiente.getDonacion().getDonante();
        Persona persona = donante.getPersona();

        return persona.getDocumento() != null
            && persona.getDocumento().getDetalle() != null
            && persona.getDocumento().getDetalle().equalsIgnoreCase(documento);
    }
}

package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.OpcionEntidad;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Prioridad;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonacionesService;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;

@Service
public class AsignacionService {
    private List<AsignacionesPosibles> asignacionesPosibles;
    private List<Asignacion> asignacionesRealizadas;
    private final NotificacionClient notificador;
    private List<AlgoritmoAsignacion> algoritmos;
    private final GestorDonacionesService gestorDonaciones;

    public AsignacionService(
        List<AsignacionesPosibles> asignacionesPosibles,
        List<Asignacion> asignacionesRealizadas,
        GestorDonacionesService gestorDonaciones,
        NotificacionClient notificador
    ) {
        this.asignacionesPosibles = asignacionesPosibles;
        this.asignacionesRealizadas = asignacionesRealizadas;
        this.notificador = notificador;
        this.gestorDonaciones = gestorDonaciones;

        this.algoritmos = new ArrayList<>();
        this.algoritmos.add(new Prioridad(this));
        this.algoritmos.add(new CompatibilidadSemantica());
    }

    public void agregarAsignacionesPosibles() {
        LocalDate fechaAyer = LocalDate.now().minusDays(1);

        List<DonacionIndependiente> donacionesUltDia = gestorDonaciones.getDonacionesIndependientes().stream()
            .filter(donacion -> fechaAyer.equals(donacion.getFecha()))
            .toList();

        for (DonacionIndependiente donacion : donacionesUltDia) {
            AsignacionesPosibles asignacion = new AsignacionesPosibles(donacion, algoritmos, asignacionesPosibles.size() + 1);
            this.asignacionesPosibles.add(asignacion);
        }
    }

    public void asignarDonacion(int idAsigPos, int indexEntidad) {
        AsignacionesPosibles seleccionado = this.asignacionesPosibles.stream()
            .filter(a -> a.getId() == idAsigPos)
            .findFirst()
            .orElse(null);

        if (seleccionado == null) {
            throw new IllegalArgumentException("No se encontro la asignacion con el ID proporcionado.");
        }

        OpcionEntidad opcion = seleccionado.obtenerOpcionEntidad(indexEntidad);

        Asignacion nuevaAsignacion = new Asignacion(seleccionado.getDonacion(), opcion.getEntidad(), opcion.getNecesidad());
        this.asignacionesRealizadas.add(nuevaAsignacion);
        opcion.getNecesidad().agregarAsignacion(nuevaAsignacion);

        notificarAsignacion(seleccionado.getDonacion(), opcion.getEntidad());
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

    private void notificarAsignacion(DonacionIndependiente donacion, EntidadBeneficiaria entidad) {
        Contacto contactoEntidad = entidad.getPersonaJuridica().obtenerContactoPredeterminado();
        Contacto contactoDonante = donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado();

        String subcategoria = donacion.getCriterio().getSubcategoria().getNombre();

        String mensajeEntidad = "Se ha asignado una donacion de " + subcategoria + " a su entidad.";
        String mensajeDonante = "Su donacion de " + subcategoria + " ha sido asignada a " + entidad.getPersonaJuridica().getRazonSocial() + ".";

        this.notificador.enviarNotificacion(contactoEntidad, mensajeEntidad);
        this.notificador.enviarNotificacion(contactoDonante, mensajeDonante);
    }

    public void cargarFotos() {
        // TODO: implementar logica
    }

    public int obtenerCantAsignaciones(EntidadBeneficiaria entidad, Integer mesesAtras) {
        final LocalDateTime fechaLimite = mesesAtras != null ?
            LocalDateTime.now().minusMonths(mesesAtras) : null;

        return (int) asignacionesRealizadas.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad) &&
                    (fechaLimite == null || asignacion.getFecha().isAfter(fechaLimite)))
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

    public void setAsignacionesRealizadas(List<Asignacion> asignacionesRealizadas) {
        this.asignacionesRealizadas = asignacionesRealizadas;
    }

    public void setAlgoritmos(List<AlgoritmoAsignacion> algoritmos) {
        this.algoritmos = algoritmos;
    }
}

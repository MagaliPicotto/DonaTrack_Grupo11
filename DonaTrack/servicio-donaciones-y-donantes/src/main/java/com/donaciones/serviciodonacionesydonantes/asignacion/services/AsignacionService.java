package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.util.ArrayList;
import java.util.List;
import java.time.LocalDateTime;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Prioridad;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonacionesService;

public class AsignacionService {
    private List<AsignacionesPosibles> asignacionesPosibles;
    private List<Asignacion> asignacionesRealizadas;
    private NotificacionClient notificador;
    private List<AlgoritmoAsignacion> algoritmos;
    private final GestorDonacionesService gestorDonaciones;

    public AsignacionService(List<AsignacionesPosibles> asignacionesPosibles, List<Asignacion> asignacionesRealizadas) {
        this.asignacionesPosibles = asignacionesPosibles;
        this.asignacionesRealizadas = asignacionesRealizadas;
        this.notificador = new NotificacionClient();
        this.gestorDonaciones = new GestorDonacionesService();

        this.algoritmos = new ArrayList<>(algoritmos);
        this.algoritmos.add(new Prioridad(this));
        this.algoritmos.add(new CompatibilidadSemantica());
    }
    
    public void agregarAsignacionesPosibles() {
        LocalDateTime inicio = LocalDateTime.now().minusDays(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime fin = LocalDateTime.now().minusDays(1).withHour(23).withMinute(59).withSecond(59).withNano(999999999);

        List<DonacionIndependiente> donacionesUltDia = gestorDonaciones.obtenerDonacionesPorFecha(inicio, fin);

        for (DonacionIndependiente donacion : donacionesUltDia) {
            AsignacionesPosibles asignacion = new AsignacionesPosibles(donacion, algoritmos);
            this.asignacionesPosibles.add(asignacion);
        }
    }

    public void asignarDonacion(DonacionIndependiente donacion, EntidadBeneficiaria entidadBeneficiaria, Necesidad necesidad) {
        // TODO: implementar lógica
    }

    public List<AlgoritmoAsignacion> getAlgoritmos() {
        return algoritmos;
    }

    public void agregarAlgoritmo(AlgoritmoAsignacion algoritmo) {
        this.algoritmos.add(algoritmo);
    }

    private void notificarAsignacion(Contacto contacto) {
        // TODO: implementar lógica
    }

    /*public boolean confirmarRecepcion(Entrega entrega) {
        // TODO: implementar lógica
        return true;
    }*/

   //  ↑ FALTA HACER !!!!

    public void cargarFotos() {
        // TODO: implementar lógica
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

    public NotificacionClient getNotificador() {
        return this.notificador;
    }

    public void setNotificador(NotificacionClient notificador) {
        this.notificador = notificador;
    }

    public void setAlgoritmos(List<AlgoritmoAsignacion> algoritmos) {
        this.algoritmos = algoritmos;
    }
}
package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.Asignacion;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.Prioridad;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.Donacion;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.services.NotificacionClient;

public class AsignacionService {

    private DonacionIndependiente donacion;
    private List<AsignacionesPosibles> asignacionesPosibles;
    private List<Asignacion> asignacionesRealizadas;
    private NotificacionClient notificador;
    private List<AlgoritmoAsignacion> algoritmos;
 
     public AsignacionService(List<AsignacionesPosibles> asignacionesPosibles,
                            List<Asignacion> asignacionesRealizadas,
                            NotificacionClient notificador) {
        this.asignacionesPosibles = asignacionesPosibles;
        this.asignacionesRealizadas = asignacionesRealizadas;
        this.notificador = notificador;

        this.algoritmos = new ArrayList<>(algoritmos);
        this.algoritmos.add(new Prioridad(donacion, this));
        this.algoritmos.add(new CompatibilidadSemantica(donacion));
    }
    public void agregarAsignacionesPosibles(AsignacionesPosibles asignacionesPosibles) {
        this.asignacionesPosibles.add(asignacionesPosibles);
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

    public int obtenerCantDonaciones(EntidadBeneficiaria entidad) {
        return (int) asignacionesRealizadas.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad))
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
package com.donaciones.serviciodonacionesydonantes.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.models.asignacionesModel.Asignacion;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.Donacion;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;

public class AsignacionService {

    private Donacion donacion;
    private List<EntidadBeneficiaria> entidadesPosibles;
    private List<AlgoritmoAsignacion> algoritmos;
 
    public AsignacionService(Donacion donacion, List<AlgoritmoAsignacion> algoritmos) {
        this.donacion = donacion;
        this.algoritmos = algoritmos != null ? algoritmos : new ArrayList<>();
        this.entidadesPosibles = new ArrayList<>();
    }
 
    public Donacion getDonacion() { 
         return donacion; 
    }
    
    public void setDonacion(Donacion donacion) { 
        this.donacion = donacion; 
    }
    
    public List<EntidadBeneficiaria> getEntidadesPosibles() { 
        return entidadesPosibles; }
    
    public void setEntidadesPosibles(List<EntidadBeneficiaria> entidadesPosibles) { 
        this.entidadesPosibles = entidadesPosibles; 
    }
    
    public List<AlgoritmoAsignacion> getAlgoritmos() { 
        return algoritmos; 
    }
    
    public void setAlgoritmos(List<AlgoritmoAsignacion> algoritmos) { 
        this.algoritmos = algoritmos;
    }

    public List<EntidadBeneficiaria> obtenerEntidadesPosibles() {
        this.entidadesPosibles = new ArrayList<>();
        // Por cada segmento en depósito de la donación, se ejecutan
        // los algoritmos y se acumulan las entidades candidatas.
        return this.entidadesPosibles;
    }
 
    public List<EntidadBeneficiaria> filtrarEntidades() {
        List<EntidadBeneficiaria> coincidencias = new ArrayList<>();
        // Lógica de intersección entre los rankings de cada algoritmo.
        return coincidencias;
    }
 
    public Asignacion asignar(EntidadBeneficiaria entidad) {
        NotificacionClient notificacionClient = new NotificacionClient();
        Long idDestinatario = Long.valueOf(entidad.getPersonaJuridica().getDocumento());

        notificacionClient.enviarNotificacion(idDestinatario, "Se te ha asignado una donación");
        
        return new Asignacion(null, entidad, LocalDateTime.now());
    }
 
}
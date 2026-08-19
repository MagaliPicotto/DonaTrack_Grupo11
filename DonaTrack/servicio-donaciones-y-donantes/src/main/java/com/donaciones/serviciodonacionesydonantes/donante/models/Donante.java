package com.donaciones.serviciodonacionesydonantes.donante.models;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;    

public class Donante {
    private Persona persona;
    private List<Donacion> donaciones;
    private LocalDate ultimaInteraccion;
    private boolean notificadoPorInactividad;
    private int id;

    public Donante(Persona persona, List<Donacion> donaciones, int id) {
        this.persona = persona;
        this.donaciones = donaciones != null ? donaciones : new ArrayList<>();
        this.ultimaInteraccion = LocalDate.now();
        this.notificadoPorInactividad = false;
        this.id = id;
    }

    public Persona getPersona() {
        return this.persona;
    }

    public void setPersona(Persona persona) {
        this.persona = persona;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getId(){
        return this.id;
    }

    public List<Donacion> getDonaciones() {
        return this.donaciones;
    }

    public void setDonaciones(List<Donacion> donaciones) {
        this.donaciones = donaciones;
    }

    public void agregarDonacion(Donacion donacion) {
        this.donaciones.add(donacion);
        this.ultimaInteraccion = LocalDate.now();
        this.notificadoPorInactividad = false;
    }

    public boolean estaInactivoHace(int dias) {
        return ChronoUnit.DAYS.between(ultimaInteraccion, LocalDate.now()) >= dias;
    }

    public LocalDate getUltimaInteraccion() {
        return ultimaInteraccion;
    }

    public boolean isNotificadoPorInactividad() {
        return notificadoPorInactividad;
    }

    public void setNotificadoPorInactividad(boolean notificadoPorInactividad) {
        this.notificadoPorInactividad = notificadoPorInactividad;
    }

    private void notificarInactividad() {
        NotificacionClient notificacionClient = new NotificacionClient();
        notificacionClient.enviarNotificacion(this.persona.obtenerContactoPredeterminado(), "Inactividad detectada");
        this.notificadoPorInactividad = true;
    }

    public void verificarInactividad(int dias) {
        if (estaInactivoHace(dias) && !notificadoPorInactividad) {
            notificarInactividad();
        }
    }
}

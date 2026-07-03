package com.donaciones.serviciodonacionesydonantes.donante.models;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.Donacion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;

public class Donante {
    private Persona persona;
    private List<Donacion> donaciones;
    private LocalDate ultimaInactivacion;
    private boolean notificacionesActivadas;
    private boolean notificadoInactividad;
    private int id;

    public Donante(Persona persona, List<Donacion> donaciones, int id) {
        this.persona = persona;
        this.donaciones = donaciones != null ? donaciones : new ArrayList<>();
        this.ultimaInactivacion = LocalDate.now();
        this.notificacionesActivadas = true;
        this.notificadoInactividad = false;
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

    public int getId() {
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
        this.ultimaInactivacion = LocalDate.now();
        this.notificadoInactividad = false;
    }

    public boolean estaActivoHace(int dias) {
        return ChronoUnit.DAYS.between(ultimaInactivacion, LocalDate.now()) < dias;
    }

    public boolean estaInactivoHace(int dias) {
        return !estaActivoHace(dias);
    }

    public LocalDate getUltimaInactivacion() {
        return ultimaInactivacion;
    }

    public void setUltimaInactivacion(LocalDate ultimaInactivacion) {
        this.ultimaInactivacion = ultimaInactivacion;
    }

    public LocalDate getUltimaInteraccion() {
        return ultimaInactivacion;
    }

    public void setUltimaInteraccion(LocalDate ultimaInteraccion) {
        this.ultimaInactivacion = ultimaInteraccion;
    }

    public boolean isNotificacionesActivadas() {
        return notificacionesActivadas;
    }

    public void setNotificacionesActivadas(boolean notificacionesActivadas) {
        this.notificacionesActivadas = notificacionesActivadas;
    }

    public boolean isNotificadoInactividad() {
        return notificadoInactividad;
    }

    public void setNotificadoInactividad(boolean notificadoInactividad) {
        this.notificadoInactividad = notificadoInactividad;
    }
}

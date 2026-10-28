package com.donaciones.serviciodonacionesydonantes.donante.models;

import java.util.UUID;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;

public class Donante {
    private Persona persona;
    private List<Donacion> donaciones;
    private LocalDate ultimaInteraccion;
    private boolean notificadoPorInactividad;
    private UUID id;

    public Donante(Persona persona, List<Donacion> donaciones, UUID id) {
        this.persona = persona;
        this.donaciones = donaciones != null ? donaciones : new ArrayList<>();
        this.ultimaInteraccion = LocalDate.now();
        this.notificadoPorInactividad = false;
        this.id = id != null ? id : UUID.randomUUID();
    }

    public Persona getPersona() {
        return this.persona;
    }

    public void setPersona(Persona persona) {
        this.persona = persona;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getId(){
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

    public boolean debeNotificarInactividad(int dias) {
        return !this.donaciones.isEmpty() && estaInactivoHace(dias) && !this.notificadoPorInactividad;
    }

    public LocalDate getUltimaInteraccion() {
        return ultimaInteraccion;
    }

    public void setUltimaInteraccion(LocalDate ultimaInteraccion) {
        this.ultimaInteraccion = ultimaInteraccion;
    }

    public boolean isNotificadoPorInactividad() {
        return notificadoPorInactividad;
    }

    public void setNotificadoPorInactividad(boolean notificadoPorInactividad) {
        this.notificadoPorInactividad = notificadoPorInactividad;
    }
}

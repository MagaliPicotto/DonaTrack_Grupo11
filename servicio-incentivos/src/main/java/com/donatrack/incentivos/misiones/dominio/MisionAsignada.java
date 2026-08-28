package com.donatrack.incentivos.misiones.dominio;

import java.time.LocalDate;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;

public class MisionAsignada {

    private Mision mision;
    private LocalDate fechaCompletada;
    private int progreso;

    public MisionAsignada(Mision mision, int progreso, LocalDate fechaCompletada) {
        this.mision = mision;
        this.progreso = progreso;
        this.fechaCompletada = fechaCompletada;
    }

    public Mision getMision() {
        return mision;
    }

    public void setMision(Mision mision) {
        this.mision = mision;
    }

    public LocalDate getFechaCompletada() {
        return fechaCompletada;
    }

    public void setFechaCompletada(LocalDate fechaCompletada) {
        this.fechaCompletada = fechaCompletada;
    }

    public int getProgreso() {
        return progreso;
    }

    public void setProgreso(int progreso) {
        this.progreso = progreso;
    }

    public int medirProgreso(HistorialDonaciones historial) {
        this.progreso = mision.medirProgreso(historial, this);
        return this.progreso;
    }

    public Insignia obtenerInsignia() {
        return mision.getInsignia();
    }

    public void completar() {
        this.fechaCompletada = LocalDate.now();
    }

    public boolean verificarPerdidaProgreso() {
        return this.progreso == 0;
    }
}

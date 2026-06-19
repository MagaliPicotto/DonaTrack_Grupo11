package com.donatrack.incentivos.misiones.dominio;

import java.time.LocalDate;

public class MisionCompletada {

    private Mision mision;
    private Insignia insignia;
    private LocalDate fechaCompletada;

    public MisionCompletada(Mision mision, Insignia insignia, LocalDate fechaCompletada) {
        this.mision = mision;
        this.insignia = insignia;
        this.fechaCompletada = fechaCompletada;
    }

    public Mision getMision() {
        return mision;
    }

    public void setMision(Mision mision) {
        this.mision = mision;
    }

    public Insignia getInsignia() {
        return insignia;
    }

    public void setInsignia(Insignia insignia) {
        this.insignia = insignia;
    }

    public LocalDate getFechaCompletada() {
        return fechaCompletada;
    }

    public void setFechaCompletada(LocalDate fechaCompletada) {
        this.fechaCompletada = fechaCompletada;
    }
}

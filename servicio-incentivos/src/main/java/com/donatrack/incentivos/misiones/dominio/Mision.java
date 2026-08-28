package com.donatrack.incentivos.misiones.dominio;

import java.util.Objects;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;

public abstract class Mision {

    private String descripcion;
    private Insignia insignia;

    protected Mision(String descripcion, Insignia insignia) {
        this.descripcion = descripcion;
        this.insignia = insignia;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Insignia getInsignia() {
        return insignia;
    }

    public void setInsignia(Insignia insignia) {
        this.insignia = insignia;
    }

    public abstract int objetivo();

    public abstract int medirProgreso(HistorialDonaciones historial, MisionAsignada misionAsignada);

    public boolean estaCompleta(HistorialDonaciones historial, MisionAsignada misionAsignada) {
        return medirProgreso(historial, misionAsignada) >= objetivo();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof Mision mision)) {
            return false;
        }
        return Objects.equals(descripcion, mision.descripcion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(descripcion);
    }
}

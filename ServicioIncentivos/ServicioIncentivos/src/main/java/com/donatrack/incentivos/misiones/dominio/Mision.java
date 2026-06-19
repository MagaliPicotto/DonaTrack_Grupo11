package com.donatrack.incentivos.misiones.dominio;

import java.util.Objects;

import com.donatrack.incentivos.estadisticas.dominio.HistorialDonaciones;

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

    public abstract int medirProgreso(HistorialDonaciones historial);

    public boolean estaCompleta(HistorialDonaciones historial) {
        return medirProgreso(historial) >= objetivo();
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

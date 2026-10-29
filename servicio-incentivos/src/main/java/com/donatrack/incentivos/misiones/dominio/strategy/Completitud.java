package com.donatrack.incentivos.misiones.dominio.strategy;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

@Entity
@DiscriminatorValue("COMPLETITUD")
public class Completitud extends Mision {

    @Column(name = "cantidad_objetivo")
    private int cantidadCategoria;

    /** Requerido por JPA. */
    protected Completitud() {
    }

    public Completitud(String descripcion, Insignia insignia, int cantidadCategoria) {
        super(descripcion, insignia);
        this.cantidadCategoria = cantidadCategoria;
    }

    public int getCantidadCategoria() {
        return cantidadCategoria;
    }

    public void setCantidadCategoria(int cantidadCategoria) {
        this.cantidadCategoria = cantidadCategoria;
    }

    @Override
    public int objetivo() {
        return cantidadCategoria;
    }

    @Override
    public int medirProgreso(HistorialDonaciones historial, MisionAsignada misionAsignada) {
        return historial.categoriasDistintas();
    }
}

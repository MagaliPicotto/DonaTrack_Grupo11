package com.donatrack.incentivos.misiones.dominio.strategy;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

public class Completitud extends Mision {

    private int cantidadCategoria;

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

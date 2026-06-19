package com.donatrack.incentivos.misiones.dominio.strategy;

import com.donatrack.incentivos.estadisticas.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;

public class Racha extends Mision {

    private int cantidadMeses;

    public Racha(String descripcion, Insignia insignia, int cantidadMeses) {
        super(descripcion, insignia);
        this.cantidadMeses = cantidadMeses;
    }

    public int getCantidadMeses() {
        return cantidadMeses;
    }

    public void setCantidadMeses(int cantidadMeses) {
        this.cantidadMeses = cantidadMeses;
    }

    @Override
    public int objetivo() {
        return cantidadMeses;
    }

    @Override
    public int medirProgreso(HistorialDonaciones historial) {
        return historial.obtenerUltimaRachaMeses();
    }
}

package com.donatrack.incentivos.misiones.dominio.strategy;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

public class DonacionesExitosas extends Mision {

    private int cantidadDonacionesEntregadas;

    public DonacionesExitosas(String descripcion, Insignia insignia, int cantidadDonacionesEntregadas) {
        super(descripcion, insignia);
        this.cantidadDonacionesEntregadas = cantidadDonacionesEntregadas;
    }

    public int getCantidadDonacionesEntregadas() {
        return cantidadDonacionesEntregadas;
    }

    public void setCantidadDonacionesEntregadas(int cantidadDonacionesEntregadas) {
        this.cantidadDonacionesEntregadas = cantidadDonacionesEntregadas;
    }

    @Override
    public int objetivo() {
        return cantidadDonacionesEntregadas;
    }

    @Override
    public int medirProgreso(HistorialDonaciones historial, MisionAsignada misionAsignada) {
        return (int) historial.donacionesEntregadas();
    }
}

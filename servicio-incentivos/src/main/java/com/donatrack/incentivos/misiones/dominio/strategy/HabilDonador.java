package com.donatrack.incentivos.misiones.dominio.strategy;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

public class HabilDonador extends Mision {

    private int cantidadBienesEnUnaDonacion;

    public HabilDonador(String descripcion, Insignia insignia, int cantidadBienesEnUnaDonacion) {
        super(descripcion, insignia);
        this.cantidadBienesEnUnaDonacion = cantidadBienesEnUnaDonacion;
    }

    public int getCantidadBienesEnUnaDonacion() {
        return cantidadBienesEnUnaDonacion;
    }

    public void setCantidadBienesEnUnaDonacion(int cantidadBienesEnUnaDonacion) {
        this.cantidadBienesEnUnaDonacion = cantidadBienesEnUnaDonacion;
    }

    @Override
    public int objetivo() {
        return cantidadBienesEnUnaDonacion;
    }

    @Override
    public int medirProgreso(HistorialDonaciones historial, MisionAsignada misionAsignada) {
        return historial.obtenerMaximaCantidadBienesEnUnaDonacion();
    }
}

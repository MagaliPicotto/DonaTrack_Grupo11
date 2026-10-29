package com.donatrack.incentivos.misiones.dominio.strategy;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

@Entity
@DiscriminatorValue("HABIL_DONADOR")
public class HabilDonador extends Mision {

    @Column(name = "cantidad_objetivo")
    private int cantidadBienesEnUnaDonacion;

    /** Requerido por JPA. */
    protected HabilDonador() {
    }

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

package com.donatrack.incentivos.misiones.dominio.strategy;

import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

@Entity
@DiscriminatorValue("RACHA")
public class Racha extends Mision {

    @Column(name = "cantidad_objetivo")
    private int cantidadMeses;

    /** Requerido por JPA. */
    protected Racha() {
    }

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
    public int medirProgreso(HistorialDonaciones historial, MisionAsignada misionAsignada) {
        return historial.obtenerUltimaRachaMeses();
    }

    @Override
    public List<String> mensajesPorCambioDeProgreso(int progresoAnterior, int progresoNuevo) {
        if (progresoAnterior > 0 && progresoNuevo == 0) {
            return List.of("Se corto tu racha de la mision " + getDescripcion());
        }
        return List.of();
    }
}

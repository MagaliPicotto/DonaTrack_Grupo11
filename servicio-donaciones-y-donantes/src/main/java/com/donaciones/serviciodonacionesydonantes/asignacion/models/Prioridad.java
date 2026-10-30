package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;

public class Prioridad extends AlgoritmoAsignacion {
    private final GestorAsignacion gestorAsignacion;
    private final int limiteOpciones = 10;
    private final int mesesAtras = 3;

    public Prioridad(GestorAsignacion gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    @Override
    public List<AsignacionPosible> armarRanking(
        DonacionIndependiente donacion,
        List<EntidadBeneficiaria> entidades,
        boolean incluirSatisfechas
    ) {
        List<AsignacionPosible> ranking = filtrarEntidades(donacion, entidades, incluirSatisfechas);

        ranking.sort((o1, o2) -> {
            EntidadBeneficiaria entidad1 = o1.getEntidad();
            EntidadBeneficiaria entidad2 = o2.getEntidad();
            // Obtener cantidad de asignaciones del último trimestre (3 meses)
            int cantAsignaciones = this.gestorAsignacion.obtenerCantAsignaciones(entidad1, this.mesesAtras);
            int cantAsignaciones2 = this.gestorAsignacion.obtenerCantAsignaciones(entidad2, this.mesesAtras);

            return Integer.compare(cantAsignaciones, cantAsignaciones2);
        });

        if (ranking.size() > this.limiteOpciones) {
            return ranking.subList(0, this.limiteOpciones);
        }

        return ranking;
    }
}

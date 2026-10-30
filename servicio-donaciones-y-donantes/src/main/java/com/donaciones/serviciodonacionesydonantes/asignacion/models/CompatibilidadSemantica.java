package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.Comparator;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class CompatibilidadSemantica extends AlgoritmoAsignacion {
    private final int limiteOpciones = 10;

    public CompatibilidadSemantica() {}

    @Override
    public List<AsignacionPosible> armarRanking(
        DonacionIndependiente donacion,
        List<EntidadBeneficiaria> entidades,
        boolean incluirSatisfechas
    ) {
        List<AsignacionPosible> opciones = filtrarEntidades(donacion, entidades, incluirSatisfechas);
        opciones.sort(Comparator.comparingDouble(opcion -> diferencia(donacion, opcion.getNecesidad())));

        if (opciones.size() > this.limiteOpciones) {
            return opciones.subList(0, this.limiteOpciones);
        }
        return opciones;
    }

    // Cantidad de la donación menos lo que todavía le falta a la necesidad (solicitada - cubierta).
    private float diferencia(DonacionIndependiente donacion, Necesidad necesidad) {
        float faltante = necesidad.getCantidadSolicitada() - necesidad.cantidadCubierta();
        return donacion.cantidadTotal() - faltante;
    }
}

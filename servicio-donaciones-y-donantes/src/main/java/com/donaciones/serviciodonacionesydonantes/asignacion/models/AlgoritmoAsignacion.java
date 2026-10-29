package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public abstract class AlgoritmoAsignacion {
    /*
        Genera un ranking de hasta 10 opciones (entidad + necesidad) candidatas
        para recibir la donación, según el criterio propio del algoritmo.
        Con incluirSatisfechas=false solo se consideran necesidades que todavía no están cubiertas.
     */
    public abstract List<AsignacionPosible> armarRanking(
        DonacionIndependiente donacion,
        List<EntidadBeneficiaria> entidades,
        boolean incluirSatisfechas
    );

    protected List<AsignacionPosible> filtrarEntidades(
        DonacionIndependiente donacion,
        List<EntidadBeneficiaria> entidades,
        boolean incluirSatisfechas
    ) {
        Subcategoria subcategoriaDonacion = donacion.getSubcategoria();
        if (subcategoriaDonacion == null || subcategoriaDonacion.getNombre() == null) {
            return new ArrayList<>();
        }

        String nombreSubcategoriaDonacion = subcategoriaDonacion.getNombre();
        LocalDate hoy = LocalDate.now();
        List<AsignacionPosible> opciones = new ArrayList<>();

        for (EntidadBeneficiaria entidad : entidades) {
            for (Necesidad necesidad : entidad.getNecesidades()) {
                boolean mismaSubcategoria = nombreSubcategoriaDonacion.equals(necesidad.getSubcategoria().getNombre());
                // esElegible va antes de estaSatisfecha: actualiza el período de una recurrente vencida.
                if (mismaSubcategoria && necesidad.esElegible(hoy) && (incluirSatisfechas || !necesidad.estaSatisfecha())) {
                    if (necesidad.entidadBeneficiaria() == null) {
                        necesidad.asignarEntidad(entidad);
                    }
                    opciones.add(new AsignacionPosible(donacion, necesidad));
                }
            }
        }
        return opciones;
    }
}

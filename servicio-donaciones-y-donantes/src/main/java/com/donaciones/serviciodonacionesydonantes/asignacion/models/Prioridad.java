package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.AsignacionService;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class Prioridad extends AlgoritmoAsignacion {
    private final AsignacionService gestorAsignacion;
    private final int limiteOpciones = 10;
    private final int mesesAtras = 3;

    public Prioridad(AsignacionService gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    @Override
    public List<OpcionEntidad> armarRanking(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades) {
        List<OpcionEntidad> ranking = filtrarEntidades(donacion, entidades);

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

    @Override
    protected List<OpcionEntidad> filtrarEntidades(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades) {
        Subcategoria subcategoriaDonacion = donacion.getSubcategoria();
        if (subcategoriaDonacion == null || subcategoriaDonacion.getNombre() == null) {
            return new ArrayList<>();
        }

        String nombreSubcategoriaDonacion = subcategoriaDonacion.getNombre();
        List<OpcionEntidad> opciones = new ArrayList<>();

        for (EntidadBeneficiaria entidad : entidades) {
            for (Necesidad n : entidad.getNecesidades()) {
                if (nombreSubcategoriaDonacion.equals(n.getSubcategoria().getNombre())) {
                    opciones.add(new OpcionEntidad(entidad, n));
                    break;
                }
            }
        }
        return opciones;
    }
}

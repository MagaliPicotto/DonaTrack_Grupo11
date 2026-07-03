package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class CompatibilidadSemantica extends AlgoritmoAsignacion {

    @Override
    public List<OpcionEntidad> armarRanking(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades) {
        List<OpcionEntidad> entidadesValidas = filtrarEntidades(donacion, entidades);
        burbujeoPorCompatibilidad(entidadesValidas, donacion);

        if (entidadesValidas.size() > 10) {
            return entidadesValidas.subList(0, 10);
        }
        return entidadesValidas;
    }

    protected void burbujeoPorCompatibilidad(List<OpcionEntidad> lista, DonacionIndependiente donacion) {
        int n = lista.size();
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - i - 1; j++) {
                OpcionEntidad e1 = lista.get(j);
                OpcionEntidad e2 = lista.get(j + 1);

                float dif1 = donacion.cantidadTotal() - e1.getNecesidad().getCantidadSolicitada();
                float dif2 = donacion.cantidadTotal() - e2.getNecesidad().getCantidadSolicitada();

                if (dif1 > dif2) {
                    lista.set(j, e2);
                    lista.set(j + 1, e1);
                }
            }
        }
    }

    @Override
    protected List<OpcionEntidad> filtrarEntidades(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades) {
        String nombreSubcategoriaDonacion = donacion.getCriterio().getSubcategoria().getNombre();
        List<OpcionEntidad> opciones = new ArrayList<>();

        for (EntidadBeneficiaria entidad : entidades) {
            for (Necesidad necesidad : entidad.getNecesidades()) {
                if (nombreSubcategoriaDonacion.equals(necesidad.getSubcategoria().getNombre())
                    && donacion.cantidadTotal() >= necesidad.getCantidadSolicitada()) {
                    opciones.add(new OpcionEntidad(entidad, necesidad));
                    break;
                }
            }
        }
        return opciones;
    }
}

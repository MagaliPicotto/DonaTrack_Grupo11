package com.donaciones.serviciodonacionesydonantes.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.NecesidadRecurrente;

public class NecesidadService {

    private List<Necesidad> necesidades;
    private donacionService gestorDonaciones;
    private EntidadesService gestorEntidades;

    public NecesidadService(donacionService gestorDonaciones, EntidadesService gestorEntidades) {
        this.necesidades = new ArrayList<>();
        this.gestorDonaciones = gestorDonaciones;
        this.gestorEntidades = gestorEntidades;
    }

    public void crear(EntidadBeneficiaria entidad, Necesidad necesidad) {
        entidad.registrarNecesidad(necesidad);
        this.necesidades.add(necesidad);
    }

    public void modificar(Necesidad necesidad) {
        // la referencia ya está en la lista
    }

    public void eliminar(Necesidad necesidad) {
        this.necesidades.remove(necesidad);
    }

    public List<Necesidad> obtener() {
        return new ArrayList<>(this.necesidades);
    }

    public List<Necesidad> obtenerNecesidadesInsatisfechas() {
        List<Necesidad> insatisfechas = new ArrayList<>();
        for (EntidadBeneficiaria entidad : gestorEntidades.obtener()) {
            insatisfechas.addAll(entidad.obtenerNecesidadesInsatisfechas());
        }
        return insatisfechas;
    }

  /*     
    // Cubre una necesidad usando segmentos disponibles.
    // Si un segmento tiene más cantidad que la necesidad, lo divide.
 
    public void cubrirNecesidad(Necesidad necesidad) {
        List<DonacionIndependiente> disponibles = gestorDonaciones.obtenerSegmentosDisponibles(necesidad);

        for (DonacionIndependiente segmento : disponibles) {
            if (necesidad.satisfecha()) break;

            float restante = necesidad.getCantidadSolicitada() - necesidad.cantidadCubierta();
            float cantidadSegmento = segmento.cantidadTotal();

            if (cantidadSegmento > restante) {
                DonacionIndependiente segmentoResto = segmento.dividir(restante);
                if (segmentoResto != null) {
                    segmento.getDonacion().getSegmentaciones().add(segmentoResto);
                }
            
            // REVISAR EL DIVIDIR ¡¡TIRA ERROR !!!

            segmento.asignar(necesidad);
            necesidad.asignarSegmento(segmento);
            }
        }
    }
*/

    public void finalizarPeriodosNecesidadesVencidos() {
        LocalDate hoy = LocalDate.now();
        for (Necesidad necesidad : this.necesidades) {
            if (necesidad instanceof NecesidadRecurrente recurrente) {
                if (!recurrente.getPeriodoActual().calcularFinPeriodo().isAfter(hoy)) {
                    recurrente.finalizarPeriodo();
                }
            }
        }
    }

    public List<Necesidad> getNecesidades() { return necesidades; }
    public void setNecesidades(List<Necesidad> necesidades) { this.necesidades = necesidades; }
    public GestorDonaciones getGestorDonaciones() { return gestorDonaciones; }
    public void setGestorDonaciones(DonacionesService gestorDonaciones) { this.gestorDonaciones = gestorDonaciones; }
    public EntidadesService getGestorEntidades() { return gestorEntidades; }
    public void setGestorEntidades(EntidadesService gestorEntidades) { this.gestorEntidades = gestorEntidades; }
}

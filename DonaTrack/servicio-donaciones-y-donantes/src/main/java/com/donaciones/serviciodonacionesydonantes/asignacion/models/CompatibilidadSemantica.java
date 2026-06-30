package com.donaciones.serviciodonacionesydonantes.asignacion.models;
 
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
 

 
public class CompatibilidadSemantica extends AlgoritmoAsignacion {
    private DonacionIndependiente donacion; 
 
    public CompatibilidadSemantica(DonacionIndependiente donacion) {
        this.donacion = donacion;
    }

    public DonacionIndependiente getDonacion() { 
        return donacion; 
    }

    public void setDonacion(DonacionIndependiente donacion) {
        this.donacion = donacion; 
    }


    @Override
    public List<OpcionEntidad> armarRanking(DonacionIndependiente donacion, List<EntidadBeneficiaria> entidades) {
        // 1. Obtener todas las entidades (en un caso real vendrían de un repositorio/contexto)
        
        List<EntidadBeneficiaria> entidadesTotales = new ArrayList<>(); // ← !!! HAY QUE TRAER LAS ENTIDADES DE LA BD ¡¡¡

        // 2. Filtrar las entidades que NO cumplen con los requisitos mínimos
        // Debe coincidir el bien y la cantidad de la donación debe ser MAYOR O IGUAL a la necesidad
        
        List<OpcionEntidad> entidadesValidas = filtrarEntidades(entidadesTotales);

        // 3. Aplicar Algoritmo de Burbujeo (Bubble Sort) para ordenar de mayor a menor prioridad
        burbujeoPorCompatibilidad(entidadesValidas, donacion);

        // 4. Devolver hasta las primeras 10 candidatas
        if (entidadesValidas.size() > 10) {
            return entidadesValidas.subList(0, 10);
        }
        return entidadesValidas;
    }

     /** Valida que la entidad tenga al menos una necesidad del mismo bien 
     * y que la cantidad solicitada NO supere a la donación disponible.*/
   

    private void burbujeoPorCompatibilidad(List<OpcionEntidad> lista, DonacionIndependiente donacion) {
        int n = lista.size();
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - i - 1; j++) {
                
                OpcionEntidad e1 = lista.get(j);
                OpcionEntidad e2 = lista.get(j + 1);

                // Calculamos la diferencia (Cercanía a 0). 
                // Como ya filtramos antes, sabemos que donacion.getCantidad() >= necesidad.getCantidad()
                float dif1 = donacion.cantidadTotal() - e1.getNecesidad().getCantidadSolicitada();
                float dif2 = donacion.cantidadTotal() - e2.getNecesidad().getCantidadSolicitada();

                // Queremos que la menor diferencia (más cercana) vaya PRIMERO.
                // Si dif1 es mayor que dif2, significa que e2 está más cerca (tiene más prioridad), por lo que intercambiamos.
                if (dif1 > dif2) {
                    // Intercambio (Swap)
                    lista.set(j, e2);
                    lista.set(j + 1, e1);
                }
            }
        }
    }
    
    @Override
    protected List<OpcionEntidad> filtrarEntidades(List<EntidadBeneficiaria> entidades) {
        String nombreSubcategoriaDonacion = this.donacion.getCriterio().getSubcategoria().getNombre();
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

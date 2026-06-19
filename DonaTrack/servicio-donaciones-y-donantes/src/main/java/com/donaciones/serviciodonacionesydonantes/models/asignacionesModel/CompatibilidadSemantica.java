package com.donaciones.serviciodonacionesydonantes.models.asignacionesModel;
 
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;
 

 
public class CompatibilidadSemantica extends AlgoritmoAsignacion {
    private DonacionIndependiente donacion;
    private Necesidad necesidad;
 
    public CompatibilidadSemantica() {
    }
 
    public CompatibilidadSemantica(DonacionIndependiente donacion, Necesidad necesidad) {
        this.donacion = donacion;
        this.necesidad = necesidad;
    }

    public DonacionIndependiente getDonacion() { 
        return donacion; 
    }

    public void setDonacion(DonacionIndependiente donacion) {
        this.donacion = donacion; 
    }

    public Necesidad getNecesidad() {
        return necesidad; 
    }

    public void setNecesidad(Necesidad necesidad) {
        this.necesidad = necesidad; 
    }
 

    @Override
   public List<EntidadBeneficiaria> armarRanking(DonacionIndependiente donacion) {
        // 1. Obtener todas las entidades (en un caso real vendrían de un repositorio/contexto)
        
        List<EntidadBeneficiaria> entidadesValidas = new ArrayList<>();  //ContextoCompartido.getEntidades() ← !!! HAY QUE TRAER LAS ENTIDADES DE LA BD ¡¡¡

        // 2. Filtrar las entidades que NO cumplen con los requisitos mínimos
        // Debe coincidir el bien y la cantidad de la donación debe ser MAYOR O IGUAL a la necesidad
        entidadesValidas.removeIf(entidad -> !esValidaParaDonacion(entidad, donacion));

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
   

    
     
    private boolean esValidaParaDonacion(EntidadBeneficiaria entidad, DonacionIndependiente donacion) {
        for (Necesidad necesidad : entidad.getNecesidades()) {
            // Verificar mismo tipo de bien y que esté abierta
            if (necesidad.getSubcategoria().equals(donacion.getCriterio().getSubcategoria()) && !necesidad.satisfecha()) {
                // REGLA: Nunca se asigna si la donación es menor a la necesidad
                if (donacion.cantidadTotal() >= necesidad.getCantidadSolicitada()) {
                    return true; 
                }
            }
        }
        return false;
    }

    private void burbujeoPorCompatibilidad(List<EntidadBeneficiaria> lista, DonacionIndependiente donacion) {
        int n = lista.size();
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - i - 1; j++) {
                
                EntidadBeneficiaria e1 = lista.get(j);
                EntidadBeneficiaria e2 = lista.get(j + 1);

                // Buscamos la necesidad específica para esta donación en ambas entidades
                Necesidad n1 = obtenerNecesidadParaDonacion(e1, donacion);
                Necesidad n2 = obtenerNecesidadParaDonacion(e2, donacion);

                // Calculamos la diferencia (Cercanía a 0). 
                // Como ya filtramos antes, sabemos que donacion.getCantidad() >= necesidad.getCantidad()
                float dif1 = donacion.cantidadTotal() - n1.getCantidadSolicitada();
                float dif2 = donacion.cantidadTotal() - n2.getCantidadSolicitada();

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
    
  private Necesidad obtenerNecesidadParaDonacion(EntidadBeneficiaria entidad, DonacionIndependiente donacion) {
    // Recorremos la lista de necesidades una por una
    for (Necesidad n : entidad.getNecesidades()) { 
        // Aplicamos el filtro (mismo bien y que NO esté satisfecha)
        if (n.getSubcategoria().equals(donacion.getCriterio().getSubcategoria()) && !n.satisfecha()) {
            // findFirst: devolvemos la primera que cumpla
            return n; 
        }
    }
    return null; // si no ninguna necesidad que coincida
  }
}

package com.donaciones.serviciodonacionesydonantes.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Categoria;
import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.entidadModel.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoBien;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoPeriodo;
import com.donaciones.serviciodonacionesydonantes.models.enums.Unidad;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.Necesidad;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.models.necesidadModel.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.dto.NecesidadExtraordinariaDto;

public class NecesidadService {
    private List<Necesidad> necesidades;
    private DonacionService gestorDonaciones;
    private EntidadService gestorEntidades;

    public NecesidadService() {
        this.necesidades = new ArrayList<>();
        this.gestorDonaciones = new DonacionService();
        this.gestorEntidades = new EntidadService();
    }

    public NecesidadRecurrente crearNecesidadRecurrente(String documentoEntidad, String descripcion, float cantidad, String nombreSubcategoria) {
        EntidadBeneficiaria entidad = this.gestorEntidades.obtener(documentoEntidad);
        if (entidad == null) return null;

        Subcategoria subcategoria = new Subcategoria(nombreSubcategoria, new Categoria("Categoria", TipoBien.COMUN), Unidad.GRAMOS);

        NecesidadRecurrente necesidad = new NecesidadRecurrente(this.necesidades.size(), subcategoria, descripcion, TipoPeriodo.SEMANAL, cantidad);
        entidad.registrarNecesidad(necesidad);
        this.necesidades.add(necesidad);
        
        return necesidad;
    }

    public NecesidadExtraordinaria crearNecesidadExtraordinaria(String documentoEntidad, String descripcion, float cantidad, String nombreSubcategoria, String situacion) {
        EntidadBeneficiaria entidad = this.gestorEntidades.obtener(documentoEntidad);
        if (entidad == null) return null;

        Subcategoria subcategoria = new Subcategoria(nombreSubcategoria, new Categoria("Categoria", TipoBien.COMUN), Unidad.GRAMOS);

        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(this.necesidades.size(), subcategoria, descripcion, cantidad, new ArrayList<>(), situacion);
        entidad.registrarNecesidad(necesidad);
        this.necesidades.add(necesidad);

        return necesidad;
    }

    public NecesidadRecurrente modificarNecesidadRecurrente(int id, NecesidadRecurrenteDto dto) {
        Necesidad necesidad = obtener(id);
        if (necesidad instanceof NecesidadRecurrente recurrente) {
            recurrente.setDescripcion(dto.getDescripcion());
            recurrente.getSubcategoria().setNombre(dto.getNombreSubcategoria());
            recurrente.getPeriodoActual().setCantidadSolicitada(dto.getCantidad());
            return recurrente;
        }
        return null;
    }

    public NecesidadExtraordinaria modificarNecesidadExtraordinaria(int id, NecesidadExtraordinariaDto dto) {
        Necesidad necesidad = obtener(id);
        if (necesidad instanceof NecesidadExtraordinaria extraordinaria) {
            extraordinaria.setDescripcion(dto.getDescripcion());
            extraordinaria.getSubcategoria().setNombre(dto.getNombreSubcategoria());
            extraordinaria.setCantidadSolicitada(dto.getCantidad());
            extraordinaria.setSituacion(dto.getSituacion());
            return extraordinaria;
        }
        return null;
    }

    public boolean eliminar(int id) {
        Necesidad necesidad = obtener(id);
        if (necesidad == null) return false;
        
        this.necesidades.remove(necesidad);
        
        for (EntidadBeneficiaria entidad : this.gestorEntidades.getEntidades()) {
            if (entidad.getNecesidades() != null && entidad.getNecesidades().contains(necesidad)) {
                entidad.getNecesidades().remove(necesidad);
                break;
            }
        }
        return true;
    }

    public List<Necesidad> obtener() {
        return this.necesidades;
    }

    public Necesidad obtener(int id) {
        return this.necesidades.stream()
                .filter(n -> n.getId() == id)
                .findFirst()
                .orElse(null);
    }

    public List<Necesidad> obtenerNecesidadesInsatisfechas() {
        List<Necesidad> insatisfechas = new ArrayList<>();
        for (Necesidad necesidad : this.necesidades) {
            if (!necesidad.satisfecha()) {
                insatisfechas.add(necesidad);
            }
        }
        return insatisfechas;
    }

      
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
    public void setNecesidades(List<Necesidad> necesidades) { this.necesidades = necesidades;}
}

package com.donaciones.serviciodonacionesydonantes.necesidad.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.Categoria;
import com.donaciones.serviciodonacionesydonantes.bien.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.bien.models.TipoBien;
import com.donaciones.serviciodonacionesydonantes.bien.models.Unidad;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

@Service
public class GestorNecesidades {
    private List<Necesidad> necesidades;
    private int ultimoId;
    private GestorEntidadesBeneficiarias gestorEntidades;

    public GestorNecesidades() {
        this.necesidades = new ArrayList<>();
        this.ultimoId = 0;
        this.gestorEntidades = new GestorEntidadesBeneficiarias();
    }

    public NecesidadRecurrente crearNecesidadRecurrente(String documentoEntidad, String descripcion, float cantidad,
        String nombreSubcategoria) {
        return crearNecesidadRecurrente(documentoEntidad, descripcion, cantidad, nombreSubcategoria, TipoPeriodo.SEMANAL);
    }

    public NecesidadRecurrente crearNecesidadRecurrente(String documentoEntidad, String descripcion, float cantidad,
        String nombreSubcategoria, TipoPeriodo tipoPeriodo) {
        EntidadBeneficiaria entidad = this.gestorEntidades.obtenerPorDocumento(documentoEntidad);
        if (entidad == null) {
            return null;
        }

        Subcategoria subcategoria = new Subcategoria(nombreSubcategoria, new Categoria("Categoria", TipoBien.COMUN), Unidad.GRAMOS);

        this.ultimoId++;
        NecesidadRecurrente necesidad = new NecesidadRecurrente(
            this.ultimoId,
            subcategoria,
            descripcion,
            tipoPeriodo == null ? TipoPeriodo.SEMANAL : tipoPeriodo,
            cantidad
        );

        entidad.agregarNecesidad(necesidad);
        this.necesidades.add(necesidad);

        return necesidad;
    }

    public NecesidadExtraordinaria crearNecesidadExtraordinaria(String documentoEntidad, String descripcion, float cantidad,
        String nombreSubcategoria, String situacion) {
        EntidadBeneficiaria entidad = this.gestorEntidades.obtenerPorDocumento(documentoEntidad);
        if (entidad == null) {
            return null;
        }

        Subcategoria subcategoria = new Subcategoria(nombreSubcategoria, new Categoria("Categoria", TipoBien.COMUN), Unidad.GRAMOS);

        this.ultimoId++;
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(
            this.ultimoId,
            subcategoria,
            descripcion,
            cantidad,
            new ArrayList<Asignacion>(),
            situacion
        );

        entidad.agregarNecesidad(necesidad);
        this.necesidades.add(necesidad);

        return necesidad;
    }

    public NecesidadRecurrente modificarNecesidadRecurrente(int id, NecesidadRecurrenteDto dto) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (necesidad instanceof NecesidadRecurrente recurrente) {
            recurrente.setDescripcion(dto.getDescripcion());
            recurrente.getSubcategoria().setNombre(dto.getNombreSubcategoria());
            recurrente.getPeriodoActual().setCantidadSolicitada(dto.getCantidad());
            if (dto.getTipoPeriodo() != null) {
                recurrente.getPeriodoActual().setPeriodo(dto.getTipoPeriodo());
            }
            return recurrente;
        }
        return null;
    }

    public NecesidadExtraordinaria modificarNecesidadExtraordinaria(int id, NecesidadExtraordinariaDto dto) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (necesidad instanceof NecesidadExtraordinaria extraordinaria) {
            extraordinaria.setDescripcion(dto.getDescripcion());
            extraordinaria.getSubcategoria().setNombre(dto.getNombreSubcategoria());
            extraordinaria.setCantidadSolicitada(dto.getCantidad());
            extraordinaria.setSituacion(dto.getSituacion());
            return extraordinaria;
        }
        return null;
    }

    public boolean eliminarNecesidad(int id) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (necesidad == null) {
            return false;
        }

        this.necesidades.remove(necesidad);

        for (EntidadBeneficiaria entidad : this.gestorEntidades.getEntidadesBeneficiarias()) {
            if (entidad.getNecesidades() != null && entidad.getNecesidades().contains(necesidad)) {
                entidad.getNecesidades().remove(necesidad);
                break;
            }
        }
        return true;
    }

    public Necesidad obtenerNecesidad(int id) {
        return this.necesidades.stream()
            .filter(n -> n.getId() == id)
            .findFirst()
            .orElse(null);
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
    public void setNecesidades(List<Necesidad> necesidades) { this.necesidades = necesidades; }
}

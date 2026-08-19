package com.donaciones.serviciodonacionesydonantes.necesidad.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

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
import com.donaciones.serviciodonacionesydonantes.necesidad.models.PeriodoNecesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

@Service
public class GestorNecesidadService {
    private List<Necesidad> necesidades;
    //private int ultimoId;
    private GestorEntidadesBeneficiarias gestorEntidades; 

     public GestorNecesidadService() {
        this.necesidades = new ArrayList<>();
        this.gestorEntidades = new GestorEntidadesBeneficiarias();
    }

    public void crearNecesidad(String cuitEntidad, Object dto) {
        Subcategoria subcategoria = validarSubcategoria(dto.idSubcategoria());
        String tipo = validarTipoNecesidad(dto);
        EntidadBeneficiaria entidad = gestorEntidades.obtenerPorDocumento(cuitEntidad);
        if (entidad == null) return;

        Necesidad necesidad = switch (tipo) {
            case "RECURRENTE" -> {
    NecesidadRecurrenteDto r = (NecesidadRecurrenteDto) dto;
    PeriodoNecesidad periodoInicial = new PeriodoNecesidad(
            r.inicioPeriodo(),
            r.tipoPeriodo(),
            new ArrayList<>(),
            r.cantidadSolicitada()
        );
        yield new NecesidadRecurrente(
            r.idSubcategoria(),
            r.descripcion(),
            periodoInicial
        );
}
            case "EXTRAORDINARIA" -> {
                NecesidadExtraordinariaDto e = (NecesidadExtraordinariaDto) dto;
                yield new NecesidadExtraordinaria(
                    e.idSubcategoria(),
                    e.descripcion(),                 
                    e.cantidadSolicitada(),
                    new ArrayList<>(),
                    e.situacion()
                );
            }
            default -> throw new IllegalArgumentException("Tipo de necesidad no válido");
        };

        entidad.agregarNecesidad(necesidad);
        necesidades.add(necesidad);
    }

    public NecesidadRecurrente modificarNecesidadRecurrente(int id, NecesidadRecurrenteDto dto) {
        NecesidadRecurrenteDto r = (NecesidadRecurrenteDto) dto;
        NecesidadRecurrente rec = (NecesidadRecurrente) necesidad;
        
        rec.setDescripcion(r.descripcion());
        
        // guarda el periodo actual en historial antes de pisarlo
        rec.getHistorialPeriodos().add(rec.getPeriodoActual());
        
        // crea el nuevo periodo con los datos del dto
        PeriodoNecesidad nuevoPeriodo = new PeriodoNecesidad(
            r.inicioPeriodo(),
            r.tipoPeriodo(),
            new ArrayList<>(),
            r.cantidadSolicitada()
        );
        rec.setPeriodoActual(nuevoPeriodo);
            return null;
    }

    public NecesidadExtraordinaria modificarNecesidadExtraordinaria(int id, NecesidadExtraordinariaDto dto) {
        NecesidadExtraordinariaDto e = (NecesidadExtraordinariaDto) dto;
        NecesidadExtraordinaria ext = (NecesidadExtraordinaria) necesidad;

    ext.setDescripcion(e.descripcion());
    ext.setCantidadSolicitada(e.cantidadSolicitada());
    }

    public boolean eliminarNecesidad(int id) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (necesidad == null) return false;
        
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

    private String validarTipoNecesidad(Object dto) {
        if (dto instanceof NecesidadRecurrenteDto) return "RECURRENTE";
        if (dto instanceof NecesidadExtraordinariaDto) return "EXTRAORDINARIA";
        throw new IllegalArgumentException("DTO de necesidad no reconocido");
    }

    private Subcategoria validarSubcategoria(Long idSubcategoria) {
    return subcategorias.stream()
            .filter(s -> s.getId().equals(idSubcategoria))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Subcategoría no encontrada: " + idSubcategoria));
}

    public List<Necesidad> getNecesidades() { return new ArrayList<>(this.necesidades); }
    public void setNecesidades(List<Necesidad> necesidades) { this.necesidades = necesidades;}
}

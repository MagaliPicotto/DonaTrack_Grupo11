package com.donaciones.serviciodonacionesydonantes.necesidad.controllers;

import java.util.ArrayList;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.PeriodoNecesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidadService;

@RestController
@RequestMapping("/necesidades")
class NecesidadController {

    private final GestorNecesidadService gestorNecesidades;
    private final GestorEntidadesBeneficiarias gestorEntidades;
    private final GestorCategoria gestorCategoria;

    public NecesidadController(
        GestorNecesidadService gestorNecesidades,
        GestorEntidadesBeneficiarias gestorEntidades,
        GestorCategoria gestorCategoria
    ) {
        this.gestorNecesidades = gestorNecesidades;
        this.gestorEntidades = gestorEntidades;
        this.gestorCategoria = gestorCategoria;
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Necesidad> obtener(@PathVariable int id) {
        return ResponseEntity.ok(gestorNecesidades.obtenerNecesidad(id));
    }

    @PostMapping("/recurrente/{cuit}")
    public ResponseEntity<Void> crearRecurrente(@PathVariable String cuit,@RequestBody NecesidadRecurrenteDto dto) {
        PeriodoNecesidad periodoInicial = new PeriodoNecesidad(
            dto.inicioPeriodo(),
            dto.tipoPeriodo(),
            new ArrayList<>(),
            dto.cantidadSolicitada()
        );

        NecesidadRecurrente necesidad =  new NecesidadRecurrente(
            dto.id(),
            gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria()),
            dto.descripcion(),
            periodoInicial
        );
        
        gestorNecesidades.crearNecesidad(cuit, necesidad);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/extraordinaria/{cuit}")
    public ResponseEntity<Void> crearExtraordinaria(@PathVariable String cuit, @RequestBody NecesidadExtraordinariaDto dto) {
        NecesidadExtraordinaria necesidad =  new NecesidadExtraordinaria(
            dto.id(),
            gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria()),
            dto.descripcion(),                 
            dto.cantidadSolicitada(),
            new ArrayList<>(),
            dto.situacion()
        );
            
        gestorNecesidades.crearNecesidad(cuit, necesidad);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/recurrente/{id}")
    public ResponseEntity<Void> modificarRecurrente(@PathVariable int id, @RequestBody NecesidadRecurrenteDto dto) {        
        PeriodoNecesidad periodoInicial = new PeriodoNecesidad(
            dto.inicioPeriodo(),
            dto.tipoPeriodo(),
            new ArrayList<>(),
            dto.cantidadSolicitada()
        );

        NecesidadRecurrente necesidadAcualizada =  new NecesidadRecurrente(
            dto.id(),
            gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria()),
            dto.descripcion(),
            periodoInicial
        );
        
        gestorNecesidades.modificarNecesidadRecurrente(id, necesidadAcualizada);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/extraordinaria/{id}")
    public ResponseEntity<Void> modificarExtraordinaria(@PathVariable int id, @RequestBody NecesidadExtraordinariaDto dto) {
        NecesidadExtraordinaria necesidadAcualizada =  new NecesidadExtraordinaria(
            dto.id(),
            gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria()),
            dto.descripcion(),                 
            dto.cantidadSolicitada(),
            new ArrayList<>(),
            dto.situacion()
        );
        
        gestorNecesidades.modificarNecesidadExtraordinaria(id, necesidadAcualizada);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        gestorNecesidades.eliminarNecesidad(id);
        return ResponseEntity.noContent().build();
    }
}
package com.donaciones.serviciodonacionesydonantes.necesidad.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidadService;

@RestController
@RequestMapping("/necesidades")
class NecesidadController {
    private final GestorNecesidadService necesidadService;

    public NecesidadController() {
        this.necesidadService = new GestorNecesidadService();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Necesidad> obtener(@PathVariable int id) {
        Necesidad necesidad = necesidadService.obtenerNecesidad(id);
        if (necesidad == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(necesidad);
    }

    @PostMapping("/recurrente")
    public ResponseEntity<NecesidadRecurrente> crear(@RequestBody NecesidadRecurrenteDto dto) {
        NecesidadRecurrente necesidad = necesidadService.crearNecesidadRecurrente(
            dto.getDocumentoEntidad(), 
            dto.getDescripcion(), 
            dto.getCantidad(), 
            dto.getNombreSubcategoria()        
        );
        
        return ResponseEntity.ok(necesidad);
    }

    @PostMapping("/extraordinaria")
    public ResponseEntity<NecesidadExtraordinaria> crearExtraordinaria(@RequestBody NecesidadExtraordinariaDto dto) {
        NecesidadExtraordinaria necesidad = necesidadService.crearNecesidadExtraordinaria(
            dto.getDocumentoEntidad(), 
            dto.getDescripcion(), 
            dto.getCantidad(), 
            dto.getNombreSubcategoria(),
            dto.getSituacion()
        );
        
        return ResponseEntity.ok(necesidad);
    }

    @PutMapping("/recurrente/{id}")
    public ResponseEntity<NecesidadRecurrente> modificarRecurrente(@PathVariable int id, @RequestBody NecesidadRecurrenteDto dto) {
        NecesidadRecurrente modificada = necesidadService.modificarNecesidadRecurrente(id, dto);
        if (modificada == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(modificada);
    }

    @PutMapping("/extraordinaria/{id}")
    public ResponseEntity<NecesidadExtraordinaria> modificarExtraordinaria(@PathVariable int id, @RequestBody NecesidadExtraordinariaDto dto) {
        NecesidadExtraordinaria modificada = necesidadService.modificarNecesidadExtraordinaria(id, dto);
        if (modificada == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(modificada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        boolean eliminada = necesidadService.eliminar(id);
        if (!eliminada) return ResponseEntity.notFound().build();
        return ResponseEntity.noContent().build();
    }
}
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
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidadService;

@RestController
@RequestMapping("/necesidades")
class NecesidadController {
    
    private final GestorNecesidadService gestorNecesidades;

    public NecesidadController(GestorNecesidadService gestorNecesidades) {
        this.gestorNecesidades = gestorNecesidades;
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Necesidad> obtener(@PathVariable int id) {
        return ResponseEntity.ok(gestorNecesidades.obtenerNecesidad(id));
    }

    @PostMapping("/recurrente/{cuit}")
    public ResponseEntity<Void> crearRecurrente(@PathVariable String cuit,@RequestBody NecesidadRecurrenteDto dto) {
        //NecesidadRecurrente necesidad = new NecesidadRecurrente(dto.id(),dto.idSubcategoria(),dto.descripcion(),dto.cantidadSolicitada(), dto.situacion())
        gestorNecesidades.crearNecesidad(cuit, dto);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/extraordinaria/{cuit}")
    public ResponseEntity<Void> crearExtraordinaria(@PathVariable String cuit, @RequestBody NecesidadExtraordinariaDto dto) {
        gestorNecesidades.crearNecesidad(cuit, dto);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/recurrente/{id}")
    public ResponseEntity<Void> modificarRecurrente(@PathVariable int id, @RequestBody NecesidadRecurrenteDto dto) {
        gestorNecesidades.modificarNecesidadRecurrente(id, dto);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/extraordinaria/{id}")
    public ResponseEntity<Void> modificarExtraordinaria(@PathVariable int id,
                                                        @RequestBody NecesidadExtraordinariaDto dto) {
        gestorNecesidades.modificarNecesidadExtraordinaria(id, dto);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        gestorNecesidades.eliminarNecesidad(id);
        return ResponseEntity.noContent().build();
    }
}
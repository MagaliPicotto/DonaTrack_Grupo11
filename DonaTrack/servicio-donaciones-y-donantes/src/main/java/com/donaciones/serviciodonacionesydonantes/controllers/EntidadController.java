package com.donaciones.serviciodonacionesydonantes.controllers;

import com.donaciones.serviciodonacionesydonantes.dto.EntidadDto;
import com.donaciones.serviciodonacionesydonantes.services.EntidadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/entidades")
public class EntidadController {

    @Autowired
    private EntidadService entidadService;

    // GET /entidades  → lista todas
    @GetMapping
    public List<EntidadDto> listar() {
        return entidadService.listar();
    }

    // GET /entidades/123  → una sola
    @GetMapping("/{id}")
    public ResponseEntity<EntidadDto> obtener(@PathVariable int id) {
        EntidadDto entidad = entidadService.obtenerPorId(id);
        if (entidad == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(entidad);
    }

    // POST /entidades  → crea
    @PostMapping
    public ResponseEntity<EntidadDto> crear(@RequestBody EntidadDto dto) {
        EntidadDto creada = entidadService.crear(dto);
        return ResponseEntity.status(201).body(creada);
    }

    // PUT /entidades/123  → modifica
    @PutMapping("/{id}")
    public ResponseEntity<EntidadDto> modificar(@PathVariable int id,
                                                @RequestBody EntidadDto dto) {
        EntidadDto actualizada = entidadService.modificar(id, dto);
        if (actualizada == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(actualizada);
    }

    // DELETE /entidades/123  → elimina
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable int id) {
        boolean borrada = entidadService.eliminar(id);
        if (!borrada) return ResponseEntity.notFound().build();
        return ResponseEntity.noContent().build();
    }
}
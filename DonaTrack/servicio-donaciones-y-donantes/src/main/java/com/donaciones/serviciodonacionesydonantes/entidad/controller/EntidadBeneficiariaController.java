package com.donaciones.serviciodonacionesydonantes.entidad.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;

@RestController
@RequestMapping("/entidades")
public class EntidadBeneficiariaController {
    private final GestorEntidadesBeneficiarias gestorEntidadesBeneficiarias;

    public EntidadBeneficiariaController() {
        this.gestorEntidadesBeneficiarias = new GestorEntidadesBeneficiarias();
    }

    @GetMapping
    public ResponseEntity<List<EntidadBeneficiaria>> obtenerTodas() {
        return ResponseEntity.ok(gestorEntidadesBeneficiarias.getEntidadesBeneficiarias());
    }

    @GetMapping("/{documento}")
    public ResponseEntity<EntidadBeneficiaria> obtenerPorDocumento(@PathVariable String documento) {
        EntidadBeneficiaria entidad = gestorEntidadesBeneficiarias.obtenerPorDocumento(documento);
        if (entidad == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(entidad);
    }

    @PostMapping
    public ResponseEntity<EntidadBeneficiaria> crear(@RequestBody EntidadBeneficiariaDto dto) {
        EntidadBeneficiaria creada = gestorEntidadesBeneficiarias.crear(dto);
        return ResponseEntity.status(201).body(creada);
    }

    @PutMapping("/{documento}")
    public ResponseEntity<EntidadBeneficiaria> modificar(
            @PathVariable String documento,
            @RequestBody EntidadBeneficiariaDto dto) {
        EntidadBeneficiaria modificada = gestorEntidadesBeneficiarias.modificar(documento, dto);
        if (modificada == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(modificada);
    }

    @DeleteMapping("/{documento}")
    public ResponseEntity<Void> eliminar(@PathVariable String documento) {
        boolean eliminado = gestorEntidadesBeneficiarias.eliminar(documento);
        if (!eliminado) return ResponseEntity.notFound().build();
        return ResponseEntity.noContent().build();
    }
}

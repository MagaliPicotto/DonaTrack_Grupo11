package com.logistica.servicio_logistica.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.dto.EntregaDto;
import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.models.Ruta;
import com.logistica.servicio_logistica.service.GestorRuta;

@RestController
@RequestMapping("/rutas")
public class RutasController {

    private final GestorRuta gestorRuta;

    public RutasController(GestorRuta gestorRuta) {
        this.gestorRuta = gestorRuta;
    }

    @GetMapping
    public ResponseEntity<List<Ruta>> getRutas() {
        return ResponseEntity.ok(gestorRuta.getRutas());
    }

    @GetMapping("/del-dia")
    public ResponseEntity<List<Ruta>> getRutasDelDia() {
        return ResponseEntity.ok(gestorRuta.getRutasDelDia());
    }

    /**
     * Dispara la generación de rutas del día. La lógica todavía no está
     * implementada (ver {@link GestorRuta#generarRutas()}).
     */
    @PostMapping("/generar")
    public ResponseEntity<Void> generarRutas() {
        gestorRuta.generarRutas();
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{patente}/iniciar")
    public ResponseEntity<Void> iniciarRuta(@PathVariable String patente) {
        gestorRuta.iniciarRuta(patente);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{idRuta}/proxima-entrega")
    public ResponseEntity<EntregaDto> proximaEntrega(@PathVariable int idRuta) {
        Entrega entrega = gestorRuta.proximaEntrega(idRuta);
        if (entrega == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(new EntregaDto(entrega));
    }
}

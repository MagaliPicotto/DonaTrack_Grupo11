package com.logistica.servicio_logistica.ruta.controllers;

import java.time.LocalDate;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.ruta.dto.RutaDto;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

@RestController
@RequestMapping("/ruta")
public class RutaController {
    private final GestorRuta gestorRuta;

    public RutaController(GestorRuta gestorRuta) {
        this.gestorRuta = gestorRuta;
    }

    @GetMapping("/")
    public ResponseEntity<RutaDto> obtenerRuta(@RequestParam String patente,
                                                @RequestParam LocalDate fecha) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(new RutaDto(ruta));
    }

    @GetMapping("/siguiente")
    public ResponseEntity<Entrega> obtenerSiguienteDireccion(@RequestParam String patente,
                                                @RequestParam LocalDate fecha) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta == null) {
            return ResponseEntity.notFound().build();
        }

        Entrega siguienteEntrega = ruta.obtenerProximaEntrega();

        if (siguienteEntrega == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(siguienteEntrega);
    }

    @PostMapping("/iniciar")
    public ResponseEntity<String> iniciarRuta(@RequestParam String patente,
                                                @RequestParam LocalDate fecha) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta == null) {
            return ResponseEntity.notFound().build();
        }

        ruta.iniciar();
        return ResponseEntity.ok("Ruta iniciada correctamente.");
    }
}
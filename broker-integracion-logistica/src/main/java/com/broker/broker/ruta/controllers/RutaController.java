package com.broker.broker.ruta.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.autorizacion.anotaciones.Roles;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.ruta.service.EnrutadorRuta;

@RestController
@Roles({ Rol.ADMIN, Rol.CHOFER })
@RequestMapping("/rutas")
public class RutaController {
    private final EnrutadorRuta enrutadorRuta;

    public RutaController(EnrutadorRuta enrutadorRuta) {
        this.enrutadorRuta = enrutadorRuta;
    }

    /** Ruta de un camión: GET /rutas?patente=&fecha= (administración y chofer). */
    @GetMapping(params = "patente")
    public ResponseEntity<String> obtenerRuta(@RequestParam String patente, @RequestParam String fecha) {
        return enrutadorRuta.obtenerRuta(patente, fecha);
    }

    /**
     * Todas las rutas de una fecha, ya armadas (ubicación de cada camión y sus paradas con dirección, estado y
     * donaciones): GET /rutas?fecha=. Solo administración: el chofer consulta únicamente la suya.
     */
    @Roles(Rol.ADMIN)
    @GetMapping(params = "!patente")
    public ResponseEntity<String> obtenerRutasDelDia(@RequestParam String fecha) {
        return enrutadorRuta.obtenerRutasDelDia(fecha);
    }

    @GetMapping("/siguiente")
    public ResponseEntity<String> obtenerSiguienteEntrega(@RequestParam String patente, @RequestParam String fecha) {
        return enrutadorRuta.obtenerSiguienteEntrega(patente, fecha);
    }

    @PostMapping("/iniciar")
    public ResponseEntity<String> iniciarRuta(@RequestParam String patente, @RequestParam String fecha) {
        return enrutadorRuta.iniciarRuta(patente, fecha);
    }
}

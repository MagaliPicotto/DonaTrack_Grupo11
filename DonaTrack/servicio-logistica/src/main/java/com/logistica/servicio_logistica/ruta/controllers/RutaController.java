package com.logistica.servicio_logistica.ruta.controllers;

import com.logistica.servicio_logistica.ruta.dto.CrearRutaRequest;
import com.logistica.servicio_logistica.ruta.dto.RutaDto;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

import com.logistica.servicio_logistica.camion.services.GestorCamiones;

@RestController
@RequestMapping("/rutas")
public class RutaController {

    private final GestorRuta gestorRuta;
    private final GestorCamiones gestorCamiones;
    private final GestorEntregas gestorEntregas;

    public RutaController(GestorRuta gestorRuta,
                          GestorCamiones GestorCamiones,
                          GestorEntregas gestorEntregas) {
        this.gestorRuta = gestorRuta;
        this.gestorCamiones = GestorCamiones;
        this.gestorEntregas = gestorEntregas;
    }


    @GetMapping("/buscar")
    public ResponseEntity<RutaDto> obtenerRuta(@RequestParam String patente,
                                               @RequestParam LocalDate fecha) {
        return ResponseEntity.ok(new RutaDto(gestorRuta.obtenerRuta(patente, fecha)));
    }

    @PostMapping
    public ResponseEntity<Void> agregarRuta(@RequestBody CrearRutaRequest request) {
        Ruta ruta = construirRuta(request);
        gestorRuta.agregarRuta(ruta);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/batch")
    public ResponseEntity<Void> agregarVariasRutas(@RequestBody List<CrearRutaRequest> requests) {
        List<Ruta> rutas = requests.stream()
                .map(this::construirRuta)
                .toList();
        gestorRuta.agregarVariasRutas(rutas);
        return ResponseEntity.ok().build();
    }

    private Ruta construirRuta(CrearRutaRequest request) {
        var camion = gestorCamiones.buscarCamion(request.patenteCamion());
        var entregas = request.idEntregas().stream()
                .map(idEntrega -> gestorEntregas.buscarEntregaPorId(idEntrega.intValue()))
                .toList();
        return new Ruta(camion, request.fecha(), entregas);
    }
}
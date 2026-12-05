package com.broker.broker.ruta.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.autorizacion.anotaciones.Roles;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.service.VerificadorChofer;
import com.broker.broker.ruta.service.EnrutadorRuta;

@RestController
@Roles({ Rol.ADMIN, Rol.CHOFER })
@RequestMapping("/rutas")
public class RutaController {
    private final EnrutadorRuta enrutadorRuta;
    private final VerificadorChofer verificadorChofer;

    public RutaController(EnrutadorRuta enrutadorRuta, VerificadorChofer verificadorChofer) {
        this.enrutadorRuta = enrutadorRuta;
        this.verificadorChofer = verificadorChofer;
    }

    /** Ruta de un camión: GET /rutas?patente=&fecha= (administración, y el chofer solo de sus camiones). */
    @GetMapping(params = "patente")
    public ResponseEntity<String> obtenerRuta(@RequestParam String patente, @RequestParam String fecha) {
        verificadorChofer.exigirHabilitado(patente);
        return enrutadorRuta.obtenerRuta(patente, fecha);
    }

    /** Hoja de ruta: la ruta ya armada (paradas con dirección y estado, y quién la inició). */
    @GetMapping("/detalle")
    public ResponseEntity<String> obtenerDetalle(@RequestParam String patente, @RequestParam String fecha) {
        verificadorChofer.exigirHabilitado(patente);
        return enrutadorRuta.obtenerDetalleRuta(patente, fecha);
    }

    /** Solo administración: pasa la ruta a otro chofer (por ejemplo, si el que la inició no puede terminarla). */
    @Roles(Rol.ADMIN)
    @org.springframework.web.bind.annotation.PatchMapping("/chofer")
    public ResponseEntity<String> reasignarChofer(@RequestParam String patente, @RequestParam String fecha,
                                                  @RequestParam String idChofer) {
        return enrutadorRuta.reasignarChofer(patente, fecha, idChofer);
    }

    /**
     * Todas las rutas de una fecha, ya armadas (ubicación de cada camión y sus paradas con dirección, estado y
     * donaciones): GET /rutas?fecha=. Administración, y la entidad y el donante para el mapa de seguimiento (la ruta
     * del camión que lleva sus donaciones). El chofer consulta únicamente la suya.
     */
    @Roles({ Rol.ADMIN, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA })
    @GetMapping(params = "!patente")
    public ResponseEntity<String> obtenerRutasDelDia(@RequestParam String fecha) {
        return enrutadorRuta.obtenerRutasDelDia(fecha);
    }

    @GetMapping("/siguiente")
    public ResponseEntity<String> obtenerSiguienteEntrega(@RequestParam String patente, @RequestParam String fecha) {
        verificadorChofer.exigirHabilitado(patente);
        return enrutadorRuta.obtenerSiguienteEntrega(patente, fecha, verificadorChofer.idChoferQueOpera());
    }

    /** El chofer termina el recorrido después de la última parada (solo la logística propia lo registra). */
    @PostMapping("/finalizar")
    public ResponseEntity<String> finalizarRuta(@RequestParam String patente, @RequestParam String fecha) {
        verificadorChofer.exigirHabilitado(patente);
        return enrutadorRuta.finalizarRuta(patente, fecha, verificadorChofer.idChoferQueOpera());
    }

    /** Inicia la ruta y registra qué chofer la arrancó (el del token). Si ya la inició otro, logística responde 409. */
    @PostMapping("/iniciar")
    public ResponseEntity<String> iniciarRuta(@RequestParam String patente, @RequestParam String fecha) {
        verificadorChofer.exigirHabilitado(patente);
        return enrutadorRuta.iniciarRuta(patente, fecha, verificadorChofer.idChoferQueOpera());
    }
}

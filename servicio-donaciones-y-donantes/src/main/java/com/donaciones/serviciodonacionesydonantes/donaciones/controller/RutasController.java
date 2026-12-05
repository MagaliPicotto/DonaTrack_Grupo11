package com.donaciones.serviciodonacionesydonantes.donaciones.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.AvisadorInicioRuta;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.plugins.broker.BrokerRutasClient;

/**
 * Inicio de la ruta del día: donaciones le pide al broker que la inicie (con el token del chofer) y, si arrancó,
 * pasa a EN_TRASLADO las donaciones de sus paradas. El front llama solo acá.
 */
@RestController
public class RutasController {

    private final BrokerRutasClient broker;
    private final GestorDonaciones gestorDonaciones;
    private final AvisadorInicioRuta avisadorInicioRuta;

    public RutasController(BrokerRutasClient broker, GestorDonaciones gestorDonaciones,
                           AvisadorInicioRuta avisadorInicioRuta) {
        this.broker = broker;
        this.gestorDonaciones = gestorDonaciones;
        this.avisadorInicioRuta = avisadorInicioRuta;
    }

    @Roles({Rol.ADMIN, Rol.CHOFER})
    @PostMapping("/rutas/iniciar")
    public ResponseEntity<Void> iniciar(@RequestParam String patente, @RequestParam String fecha,
                                        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        broker.iniciar(patente, fecha, authorization);
        List<UUID> ids = broker.idsDonaciones(patente, fecha, authorization);
        // Entrega 3: al salir el camión se avisa a entidades y donantes, con el link al mapa de seguimiento.
        avisadorInicioRuta.alIniciarRuta(gestorDonaciones.iniciarTraslado(ids), patente);
        return ResponseEntity.ok().build();
    }
}

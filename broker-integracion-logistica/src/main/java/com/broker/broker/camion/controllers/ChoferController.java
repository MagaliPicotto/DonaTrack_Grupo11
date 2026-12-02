package com.broker.broker.camion.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.autorizacion.anotaciones.Roles;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.service.VerificadorChofer;
import com.broker.broker.camion.service.EnrutadorCamion;

/**
 * Camiones de un chofer: GET /choferes/{idChofer}/camiones. El chofer solo consulta los suyos (el id tiene que ser
 * el de su token); el admin, los de cualquiera.
 */
@RestController
@RequestMapping("/choferes")
public class ChoferController {

    private final EnrutadorCamion enrutadorCamion;
    private final VerificadorChofer verificadorChofer;

    public ChoferController(EnrutadorCamion enrutadorCamion, VerificadorChofer verificadorChofer) {
        this.enrutadorCamion = enrutadorCamion;
        this.verificadorChofer = verificadorChofer;
    }

    @Roles({ Rol.ADMIN, Rol.CHOFER })
    @GetMapping("/{idChofer}/camiones")
    public ResponseEntity<String> camionesDeChofer(@PathVariable String idChofer) {
        verificadorChofer.exigirQueSeaElMismo(idChofer);
        return enrutadorCamion.camionesDeChofer(idChofer);
    }
}

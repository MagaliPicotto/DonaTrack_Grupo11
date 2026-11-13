package com.donatrack.autenticacion.donante.controller;

import org.springframework.http.HttpStatus;
import com.donatrack.autenticacion.autorizacion.anotaciones.Roles;
import com.donatrack.autenticacion.autorizacion.models.Rol;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.donante.dto.AltaDonanteResponse;
import com.donatrack.autenticacion.donante.service.GestorAltaDonantes;
import com.fasterxml.jackson.databind.JsonNode;

import io.swagger.v3.oas.annotations.Operation;

@RestController
public class AltaDonanteController {

    private final GestorAltaDonantes gestorAltaDonantes;

    public AltaDonanteController(GestorAltaDonantes gestorAltaDonantes) {
        this.gestorAltaDonantes = gestorAltaDonantes;
    }

    @Operation(summary = "Alta de un donante en el depósito (admin)",
        description = "Cuerpo con el formato de POST /donantes del servicio de donaciones. Crea el usuario con una "
            + "contraseña temporal que le llega por mail. Si el donante ya existía sin usuario, solo le otorga el "
            + "usuario. 409 si ya tiene usuario.")
    @PostMapping("/donantes")
    @ResponseStatus(HttpStatus.CREATED)
    @Roles(Rol.ADMIN)
    public AltaDonanteResponse dar(@RequestBody JsonNode datos) {
        return gestorAltaDonantes.dar(datos);
    }
}

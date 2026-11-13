package com.donatrack.autenticacion.registro.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.autorizacion.anotaciones.Publico;
import com.donatrack.autenticacion.registro.dto.RegistroRequest;
import com.donatrack.autenticacion.registro.dto.RegistroResponse;
import com.donatrack.autenticacion.registro.service.GestorRegistro;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
public class RegistroController {

    private final GestorRegistro gestorRegistro;

    public RegistroController(GestorRegistro gestorRegistro) {
        this.gestorRegistro = gestorRegistro;
    }

    @Operation(summary = "Registrarse como donante o entidad beneficiaria",
        description = "Crea el usuario en Keycloak y la persona en el servicio de donaciones. 400 si los datos son "
            + "inválidos o el tipo no es DONANTE ni ENTIDAD_BENEFICIARIA; 409 si el email ya está registrado.")
    @Publico
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse registrar(@Valid @RequestBody RegistroRequest pedido) {
        return gestorRegistro.registrar(pedido);
    }
}

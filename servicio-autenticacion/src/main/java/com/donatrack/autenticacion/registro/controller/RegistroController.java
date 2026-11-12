package com.donatrack.autenticacion.registro.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.registro.dto.RegistroRequest;
import com.donatrack.autenticacion.registro.dto.RegistroResponse;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

@RestController
public class RegistroController {

    private final GestorUsuarios gestorUsuarios;

    public RegistroController(GestorUsuarios gestorUsuarios) {
        this.gestorUsuarios = gestorUsuarios;
    }

    @Operation(summary = "Registrarse como donante o entidad beneficiaria",
        description = "Crea el usuario en Keycloak con su contraseña y su rol. 400 si los datos son inválidos o el tipo "
            + "no es DONANTE ni ENTIDAD_BENEFICIARIA; 409 si el email ya está registrado.")
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse registrar(@Valid @RequestBody RegistroRequest pedido) {
        if (!pedido.tipo().permiteRegistro()) {
            throw new IllegalArgumentException("Solo se puede registrar como DONANTE o ENTIDAD_BENEFICIARIA.");
        }
        String id = gestorUsuarios.crear(
            new NuevoUsuario(pedido.email(), pedido.nombre(), pedido.apellido(), pedido.contrasena()), pedido.tipo());
        return new RegistroResponse(id, pedido.email(), pedido.tipo());
    }
}

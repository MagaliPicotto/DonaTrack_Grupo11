package com.donatrack.autenticacion.tokens.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.autorizacion.anotaciones.Roles;
import com.donatrack.autenticacion.autorizacion.models.Rol;
import com.donatrack.autenticacion.tokens.dto.AutorizacionRequest;
import com.donatrack.autenticacion.tokens.dto.AutorizacionResponse;
import com.donatrack.autenticacion.tokens.service.AutorizadorTokens;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/** Autorización centralizada: el resto de los servicios le preguntan acá si un pedido puede pasar. */
@RestController
public class TokenController {

    private final AutorizadorTokens autorizadorTokens;

    public TokenController(AutorizadorTokens autorizadorTokens) {
        this.autorizadorTokens = autorizadorTokens;
    }

    @Operation(summary = "Autorizar un pedido a otro servicio (uso interno)",
        description = "Solo con el token interno. Recibe el token de quien llamó al otro servicio y los roles que "
            + "exige ese endpoint. 200 con id, email y rol si está autorizado; 401 si el token es inválido, venció o "
            + "la sesión se cerró; 403 si su rol no está entre los pedidos. El token interno se reconoce como SERVICIO.")
    @PostMapping("/tokens/autorizacion")
    @Roles(Rol.SERVICIO)
    public AutorizacionResponse autorizar(@Valid @RequestBody AutorizacionRequest pedido) {
        return autorizadorTokens.autorizar(pedido.token(), pedido.roles());
    }
}

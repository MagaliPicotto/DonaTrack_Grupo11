package com.donatrack.autenticacion.tokens.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.seguridad.ResultadoValidacion;
import com.donatrack.autenticacion.tokens.dto.ValidacionRequest;
import com.donatrack.autenticacion.tokens.service.ValidadorTokens;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/** Validación centralizada de tokens de usuario para el resto de los servicios. */
@RestController
public class TokenController {

    private final ValidadorTokens validadorTokens;

    public TokenController(ValidadorTokens validadorTokens) {
        this.validadorTokens = validadorTokens;
    }

    @Operation(summary = "Validar un token de usuario (uso interno)",
        description = "Solo con el token interno. Devuelve activo = false si el token es inválido, venció, la sesión "
            + "se cerró o el usuario está deshabilitado; si está activo, el id (sub), email y rol del usuario.")
    @PostMapping("/tokens/validacion")
    @PreAuthorize("hasRole('SERVICIO')")
    public ResultadoValidacion validar(@Valid @RequestBody ValidacionRequest pedido) {
        return validadorTokens.validar(pedido.token());
    }
}

package com.donaciones.serviciodonacionesydonantes.registro.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.registro.dto.RegistroDonanteRequest;
import com.donaciones.serviciodonacionesydonantes.registro.dto.RegistroEntidadRequest;
import com.donaciones.serviciodonacionesydonantes.registro.dto.RegistroResponse;
import com.donaciones.serviciodonacionesydonantes.registro.services.GestorRegistro;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/** Registro público (R3): donantes y entidades beneficiarias se dan de alta solos y quedan con usuario para ingresar. */
@RestController
@RequestMapping("/registro")
@Publico
public class RegistroController {

    private final GestorRegistro gestorRegistro;

    public RegistroController(GestorRegistro gestorRegistro) {
        this.gestorRegistro = gestorRegistro;
    }

    @Operation(summary = "Registrarse como persona donante",
        description = "Crea el donante y su usuario. 400 si faltan datos o el contacto MAIL; 409 si el email o el "
            + "documento ya están registrados.")
    @PostMapping("/donantes")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse registrarDonante(@Valid @RequestBody RegistroDonanteRequest pedido) {
        return new RegistroResponse(gestorRegistro.registrarDonante(pedido.datos(), pedido.contrasena()));
    }

    @Operation(summary = "Registrarse como entidad beneficiaria",
        description = "Crea la entidad y su usuario. 400 si faltan datos o el contacto MAIL; 409 si el email o el CUIT "
            + "ya están registrados.")
    @PostMapping("/entidades")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse registrarEntidad(@Valid @RequestBody RegistroEntidadRequest pedido) {
        return new RegistroResponse(gestorRegistro.registrarEntidad(pedido.datos(), pedido.contrasena()).getId());
    }
}

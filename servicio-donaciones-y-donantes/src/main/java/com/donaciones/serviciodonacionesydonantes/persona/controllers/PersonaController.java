package com.donaciones.serviciodonacionesydonantes.persona.controllers;


import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

import io.swagger.v3.oas.annotations.Operation;

/** Vínculo usuario ↔ persona. Los endpoints internos solo se usan con el token interno. */
@RestController
@RequestMapping("/personas")
public class PersonaController {

    private final GestorPersonas gestor;
    private final GestorUsuarioActual usuarioActual;

    public PersonaController(GestorPersonas gestor, GestorUsuarioActual usuarioActual) {
        this.gestor = gestor;
        this.usuarioActual = usuarioActual;
    }

    @Operation(summary = "Mi persona", description = "Ids de donante y/o entidad del usuario logueado. 404 si el usuario "
        + "no tiene persona (admins y choferes).")
    @GetMapping("/yo")
    @Roles({Rol.ADMIN, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA, Rol.CHOFER})
    public PersonaUsuarioResponse yo() {
        return gestor.porUsuarioOFallar(usuarioActual.obtener().getIdUsuario());
    }

    @Operation(summary = "Persona de un usuario (uso interno)")
    @GetMapping("/por-usuario/{idUsuario}")
    @Roles(Rol.SERVICIO)
    public PersonaUsuarioResponse porUsuario(@PathVariable String idUsuario) {
        return gestor.porUsuarioOFallar(idUsuario);
    }
}

package com.donaciones.serviciodonacionesydonantes.persona.controllers;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.persona.dto.VinculoUsuarioRequest;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;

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

    @Operation(summary = "Persona con un email (uso interno)", description = "Busca por el contacto MAIL.")
    @GetMapping("/por-email")
    @Roles(Rol.SERVICIO)
    public PersonaUsuarioResponse porEmail(@RequestParam String email) {
        return gestor.porEmail(email);
    }

    @Operation(summary = "Vincular una persona a su usuario (uso interno)",
        description = "409 si la persona ya tiene otro usuario o el usuario ya es de otra persona.")
    @PatchMapping("/{id}/usuario")
    @Roles(Rol.SERVICIO)
    public ResponseEntity<Void> vincular(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @Valid @RequestBody VinculoUsuarioRequest pedido) {
        gestor.vincular(id, pedido.idUsuario());
        return ResponseEntity.noContent().build();
    }
}

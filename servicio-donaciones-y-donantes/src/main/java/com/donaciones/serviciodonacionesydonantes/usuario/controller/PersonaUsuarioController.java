package com.donaciones.serviciodonacionesydonantes.usuario.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.seguridad.UsuarioActual;
import com.donaciones.serviciodonacionesydonantes.usuario.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.usuario.dto.VinculoUsuarioRequest;
import com.donaciones.serviciodonacionesydonantes.usuario.service.GestorPersonasUsuario;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;

/** Vínculo usuario ↔ persona. Los endpoints internos solo se usan con el token interno. */
@RestController
@RequestMapping("/personas")
public class PersonaUsuarioController {

    private final GestorPersonasUsuario gestor;

    public PersonaUsuarioController(GestorPersonasUsuario gestor) {
        this.gestor = gestor;
    }

    @Operation(summary = "Mi persona", description = "Ids de donante y/o entidad del usuario logueado. 404 si el usuario "
        + "no tiene persona (admins y choferes).")
    @GetMapping("/yo")
    @PreAuthorize("hasAnyRole('ADMIN','DONANTE','ENTIDAD_BENEFICIARIA','CHOFER')")
    public PersonaUsuarioResponse yo() {
        return gestor.porUsuarioOFallar(UsuarioActual.obtener().idUsuario());
    }

    @Operation(summary = "Persona de un usuario (uso interno)")
    @GetMapping("/por-usuario/{idUsuario}")
    @PreAuthorize("hasRole('SERVICIO')")
    public PersonaUsuarioResponse porUsuario(@PathVariable String idUsuario) {
        return gestor.porUsuarioOFallar(idUsuario);
    }

    @Operation(summary = "Persona con un email (uso interno)", description = "Busca por el contacto MAIL.")
    @GetMapping("/por-email")
    @PreAuthorize("hasRole('SERVICIO')")
    public PersonaUsuarioResponse porEmail(@RequestParam String email) {
        return gestor.porEmail(email);
    }

    @Operation(summary = "Vincular una persona a su usuario (uso interno)",
        description = "409 si la persona ya tiene otro usuario o el usuario ya es de otra persona.")
    @PatchMapping("/{id}/usuario")
    @PreAuthorize("hasRole('SERVICIO')")
    public ResponseEntity<Void> vincular(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @Valid @RequestBody VinculoUsuarioRequest pedido) {
        gestor.vincular(id, pedido.idUsuario());
        return ResponseEntity.noContent().build();
    }
}

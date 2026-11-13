package com.donatrack.autenticacion.usuario.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import com.donatrack.autenticacion.autorizacion.anotaciones.Roles;
import com.donatrack.autenticacion.autorizacion.models.Rol;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.usuario.dto.AltaUsuarioLote;
import com.donatrack.autenticacion.usuario.dto.CambioEmailRequest;
import com.donatrack.autenticacion.usuario.dto.ResultadoAltaLote;
import com.donatrack.autenticacion.usuario.service.GestorUsuariosInternos;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** Endpoints internos: solo los llaman otros servicios con el token interno. */
@RestController
@RequestMapping("/usuarios")
@Roles(Rol.SERVICIO)
public class UsuariosInternosController {

    private final GestorUsuariosInternos gestor;

    public UsuariosInternosController(GestorUsuariosInternos gestor) {
        this.gestor = gestor;
    }

    @Operation(summary = "Dar usuario a un lote de personas (uso interno)",
        description = "Hasta 500 por pedido. Idempotente por email. A cada usuario nuevo le llega una contraseña "
            + "temporal por mail.")
    @PostMapping("/lote")
    public List<ResultadoAltaLote> darUsuarios(
            @RequestBody @NotEmpty @Size(max = 500) List<@Valid AltaUsuarioLote> personas) {
        return gestor.darUsuarios(personas);
    }

    @Operation(summary = "Deshabilitar un usuario (uso interno)", description = "Se usa al dar de baja la persona.")
    @PatchMapping("/{id}/deshabilitar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deshabilitar(@PathVariable String id) {
        gestor.deshabilitar(id);
    }

    @Operation(summary = "Cambiar el email de un usuario (uso interno)", description = "409 si el email ya lo usa otro.")
    @PatchMapping("/{id}/email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarEmail(@PathVariable String id, @Valid @RequestBody CambioEmailRequest pedido) {
        gestor.cambiarEmail(id, pedido.email());
    }
}

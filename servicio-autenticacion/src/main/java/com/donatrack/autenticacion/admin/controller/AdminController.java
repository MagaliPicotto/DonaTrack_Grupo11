package com.donatrack.autenticacion.admin.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import com.donatrack.autenticacion.autorizacion.anotaciones.Roles;
import com.donatrack.autenticacion.autorizacion.models.Rol;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.admin.dto.AdminResponse;
import com.donatrack.autenticacion.admin.dto.AltaAdminRequest;
import com.donatrack.autenticacion.admin.dto.ModificarAdminRequest;
import com.donatrack.autenticacion.admin.service.GestorAdmins;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/** ABML de personas administradoras (solo admins). */
@RestController
@RequestMapping("/admins")
@Roles(Rol.ADMIN)
public class AdminController {

    private final GestorAdmins gestorAdmins;

    public AdminController(GestorAdmins gestorAdmins) {
        this.gestorAdmins = gestorAdmins;
    }

    @Operation(summary = "Alta de un admin", description = "409 si el email ya está registrado.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminResponse crear(@Valid @RequestBody AltaAdminRequest pedido) {
        return gestorAdmins.crear(pedido);
    }

    @Operation(summary = "Listado de admins activos", description = "También lo usan otros servicios (token interno) "
        + "para avisarles, por ejemplo, de una entrega fallida.")
    @GetMapping
    @Roles({Rol.ADMIN, Rol.SERVICIO})
    public List<AdminResponse> listar(
            @io.swagger.v3.oas.annotations.Parameter(description = "activos (por defecto) o bajas.")
            @org.springframework.web.bind.annotation.RequestParam(required = false) String estado) {
        return gestorAdmins.listar("bajas".equalsIgnoreCase(estado));
    }

    @Operation(summary = "Reactivar", description = "Vuelve a habilitar a quien estaba dado de baja (entra con su "
        + "contraseña de siempre). 409 si no estaba dado de baja.")
    @org.springframework.web.bind.annotation.PatchMapping("/{id}/reactivar")
    public AdminResponse reactivar(@PathVariable String id) {
        return gestorAdmins.reactivar(id);
    }

    @Operation(summary = "Detalle de un admin", description = "También devuelve los dados de baja (con activo = false).")
    @GetMapping("/{id}")
    public AdminResponse obtener(@PathVariable String id) {
        return gestorAdmins.obtener(id);
    }

    @Operation(summary = "Modificar email, nombre y apellido", description = "409 si está dado de baja o el email ya lo usa otro.")
    @PutMapping("/{id}")
    public AdminResponse modificar(@PathVariable String id, @Valid @RequestBody ModificarAdminRequest pedido) {
        return gestorAdmins.modificar(id, pedido);
    }

    @Operation(summary = "Baja lógica de un admin",
        description = "Deshabilita el usuario en Keycloak (ya no puede iniciar sesión). "
            + "409 si ya estaba dado de baja o es el último admin activo.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBaja(@PathVariable String id) {
        gestorAdmins.darDeBaja(id);
    }
}

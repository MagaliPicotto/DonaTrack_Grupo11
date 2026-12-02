package com.donatrack.autenticacion.chofer.controller;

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

import com.donatrack.autenticacion.chofer.dto.ChoferResponse;
import com.donatrack.autenticacion.chofer.dto.DatosChoferRequest;
import com.donatrack.autenticacion.chofer.service.GestorChoferes;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/** ABML de choferes (solo admins). */
@RestController
@RequestMapping("/choferes")
@Roles(Rol.ADMIN)
public class ChoferController {

    private final GestorChoferes gestorChoferes;

    public ChoferController(GestorChoferes gestorChoferes) {
        this.gestorChoferes = gestorChoferes;
    }

    @Operation(summary = "Alta de un chofer", description = "Le llega por mail una contraseña temporal. 409 si el email "
        + "ya está registrado.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChoferResponse crear(@Valid @RequestBody DatosChoferRequest pedido) {
        return gestorChoferes.crear(pedido);
    }

    @Operation(summary = "Listado de choferes activos")
    @GetMapping
    public List<ChoferResponse> listar(
            @io.swagger.v3.oas.annotations.Parameter(description = "activos (por defecto) o bajas.")
            @org.springframework.web.bind.annotation.RequestParam(required = false) String estado) {
        return gestorChoferes.listar("bajas".equalsIgnoreCase(estado));
    }

    @Operation(summary = "Reactivar", description = "Vuelve a habilitar a quien estaba dado de baja (entra con su "
        + "contraseña de siempre). 409 si no estaba dado de baja.")
    @org.springframework.web.bind.annotation.PatchMapping("/{id}/reactivar")
    public ChoferResponse reactivar(@PathVariable String id) {
        return gestorChoferes.reactivar(id);
    }

    @Operation(summary = "Detalle de un chofer")
    @GetMapping("/{id}")
    public ChoferResponse obtener(@PathVariable String id) {
        return gestorChoferes.obtener(id);
    }

    @Operation(summary = "Modificar email, nombre y apellido de un chofer")
    @PutMapping("/{id}")
    public ChoferResponse modificar(@PathVariable String id, @Valid @RequestBody DatosChoferRequest pedido) {
        return gestorChoferes.modificar(id, pedido);
    }

    @Operation(summary = "Baja lógica de un chofer")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBaja(@PathVariable String id) {
        gestorChoferes.darDeBaja(id);
    }
}

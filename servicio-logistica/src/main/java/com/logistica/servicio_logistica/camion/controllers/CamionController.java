package com.logistica.servicio_logistica.camion.controllers;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.camion.dto.UbicacionCamionDto;
import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;
import com.logistica.servicio_logistica.camion.services.GestorUbicacionCamion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/camiones")
@Tag(name = "Camiones", description = "Alta, baja, modificación y consulta de la flota de camiones.")
public class CamionController {
    private static final Logger log = LoggerFactory.getLogger(CamionController.class);
    private final GestorCamiones gestorCamiones;
    private final GestorUbicacionCamion gestorUbicacion;

    public CamionController(GestorCamiones gestorCamiones, GestorUbicacionCamion gestorUbicacion) {
        this.gestorCamiones = gestorCamiones;
        this.gestorUbicacion = gestorUbicacion;
    }

    @Operation(summary = "Listar camiones", description = "Devuelve todos los camiones de la flota, estén disponibles o no.")
    @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente.")
    @GetMapping("/")
    public ResponseEntity<List<Camion>> listarCamiones() {
        return ResponseEntity.ok(gestorCamiones.getCamiones());
    }

    @Operation(summary = "Listar camiones disponibles", description = "Devuelve únicamente los camiones marcados como disponibles.")
    @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente.")
    @GetMapping("/disponible")
    public ResponseEntity<List<Camion>> listarCamionesDisponibles() {
        return ResponseEntity.ok(gestorCamiones.buscarCamionesDisponibles());
    }

    @Operation(summary = "Camiones de un chofer", description = "Camiones en los que ese chofer está habilitado.")
    @ApiResponse(responseCode = "200", description = "Camiones del chofer (vacío si no tiene ninguno).")
    @GetMapping("/chofer/{idChofer}")
    public ResponseEntity<List<Camion>> listarCamionesDeChofer(
            @Parameter(description = "Id de usuario del chofer.") @PathVariable String idChofer) {
        return ResponseEntity.ok(gestorCamiones.camionesDeChofer(idChofer));
    }

    @Operation(summary = "Obtener un camión por patente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Camión encontrado."),
        @ApiResponse(responseCode = "404", description = "No existe un camión con esa patente.")
    })
    @GetMapping("/{patente}")
    public ResponseEntity<Camion> obtenerCamion(
            @Parameter(description = "Patente del camión.") @PathVariable String patente) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(camion);
    }

    @Operation(summary = "Ubicación de un camión para el mapa",
            description = "Devuelve latitud y longitud de la última entrega cerrada (ENTREGADA o NO_RECIBIDA) de la ruta de hoy del camión, según el orden de la ruta. Si no cerró ninguna, devuelve las coordenadas del depósito.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ubicación calculada."),
        @ApiResponse(responseCode = "404", description = "No existe un camión con esa patente.")
    })
    @GetMapping("/{patente}/ubicacion")
    public ResponseEntity<UbicacionCamionDto> obtenerUbicacion(
            @Parameter(description = "Patente del camión.") @PathVariable String patente) {
        if (gestorCamiones.buscarCamion(patente) == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(gestorUbicacion.ubicar(patente, LocalDate.now()));
    }

    @Operation(summary = "Agregar un camión", description = "Da de alta un nuevo camión en la flota.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Camión agregado exitosamente."),
        @ApiResponse(responseCode = "409", description = "Ya existe un camión con esa patente.")
    })
    @PostMapping("/")
    public ResponseEntity<String> agregarCamion(@RequestBody Camion camion) {
        try {
            gestorCamiones.agregarCamion(camion);
            log.info("Camión {} dado de alta. Choferes habilitados: {}.", camion.getPatente(),
                camion.getIdsChoferes() == null ? 0 : camion.getIdsChoferes().size());
            return ResponseEntity.ok("Camión agregado exitosamente.");
    } catch (IllegalStateException e) {
            log.warn("Alta de camión rechazada: ya existe la patente {}.", camion.getPatente());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }
}

    @Operation(summary = "Cambiar disponibilidad de un camión", description = "Invierte el estado de disponibilidad actual del camión (disponible <-> no disponible).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Disponibilidad actualizada."),
        @ApiResponse(responseCode = "404", description = "No existe un camión con esa patente.")
    })

    @PatchMapping("/{patente}/disponibilidad")
    public ResponseEntity<String> cambiarDisponibilidadCamion(
            @Parameter(description = "Patente del camión.") @PathVariable String patente) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        camion.setDisponible(!camion.estaDisponible());
        gestorCamiones.guardarCamion(camion); // Guardar los cambios en el repositorio
        log.info("Camión {} cambia de disponibilidad. Disponible: {}.", patente, camion.estaDisponible());
        String mensaje = camion.estaDisponible() ? "El camión pasa a estar disponible." : "El camion deja de estar disponible.";
        return ResponseEntity.ok(mensaje);
    }

    @Operation(summary = "Modificar un camión", description = "Actualiza volumen, altura, peso y/o disponibilidad de un camión existente. La patente no se modifica.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Camión modificado exitosamente."),
        @ApiResponse(responseCode = "400", description = "Volumen, altura o peso negativos."),
        @ApiResponse(responseCode = "404", description = "No existe un camión con esa patente.")
    })
    @PatchMapping("/{patente}")
    public ResponseEntity<String> modificarCamion(
            @Parameter(description = "Patente del camión.") @PathVariable String patente,
            @RequestBody Camion camionModificado) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        if (camionModificado.getVolumen() < 0 || camionModificado.getAltura() < 0 || camionModificado.getPeso() < 0) {
            return ResponseEntity.badRequest().build();
        }

        if (camionModificado.getVolumen() != camion.getVolumen()) {
            camion.setVolumen(camionModificado.getVolumen());
        }
        if (camionModificado.getAltura() != camion.getAltura()) {
            camion.setAltura(camionModificado.getAltura());
        }
        if (camionModificado.getPeso() != camion.getPeso()) {
            camion.setPeso(camionModificado.getPeso());
        }
        if (camionModificado.estaDisponible() != camion.estaDisponible()) {
            camion.setDisponible(camionModificado.estaDisponible());
        }
        // Choferes habilitados: se reemplaza la lista si viene en el pedido (sin el campo, no se toca).
        if (camionModificado.choferesInformados()) {
            camion.setIdsChoferes(camionModificado.getIdsChoferes());
            log.info("Camión {}: se actualizan los choferes habilitados. Cantidad: {}.", patente,
                camion.getIdsChoferes() == null ? 0 : camion.getIdsChoferes().size());
        }
        gestorCamiones.guardarCamion(camion); // Guardar los cambios en el repositorio
        log.info("Camión {} modificado. Disponible: {}.", patente, camion.estaDisponible());
        return ResponseEntity.ok("Camión modificado exitosamente.");
    }

    @Operation(summary = "Eliminar un camión")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Camión eliminado exitosamente."),
        @ApiResponse(responseCode = "404", description = "No existe un camión con esa patente.")
    })
    @DeleteMapping("/{patente}")
    public ResponseEntity<String> eliminarCamion(
            @Parameter(description = "Patente del camión.") @PathVariable String patente) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        gestorCamiones.eliminarCamion(patente);
        log.info("Camión {} dado de baja.", patente);
        return ResponseEntity.ok("Camión eliminado exitosamente.");
    }
}
package com.logistica.servicio_logistica.controllers;

import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.service.GestorEntregas;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

import com.logistica.servicio_logistica.dto.EntregaDto;
import com.logistica.servicio_logistica.request.ActualizarEstadoEntregaRequest;
import com.logistica.servicio_logistica.request.AgregarDonacionRequest;
import com.logistica.servicio_logistica.request.AgregarDonacionesAsignadasRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Entregas", description = "Consulta y seguimiento de las entregas de donaciones a las entidades beneficiarias")
@RestController
@RequestMapping("/entregas")
public class EntregasController {

    private final GestorEntregas gestorEntregas;

    public EntregasController(GestorEntregas gestorEntregas) {
        this.gestorEntregas = gestorEntregas;
    }

    // No hay endpoint para crear entregas: GestorEntregas.crearEntrega() se
    // ejecuta internamente (batch de madrugada) antes de generar las rutas
    // del día, no a pedido de un cliente HTTP.

    @Operation(
            summary = "Listar entregas",
            description = "Devuelve todas las entregas registradas, con su estado actual e historial de estados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de entregas obtenido correctamente")
    })
    @GetMapping
    public ResponseEntity<List<EntregaDto>> getEntregas() {
        List<EntregaDto> dtos = gestorEntregas.getEntregas().stream()
                .map(EntregaDto::new)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @Operation(
            summary = "Obtener una entrega por id",
            description = "Busca una entrega puntual e incluye su dirección, camión asignado, carga (ids de donaciones) e historial de estados."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Entrega encontrada"),
            @ApiResponse(responseCode = "400", description = "No existe una entrega con el id indicado")
    })
    @GetMapping("/{idEntrega}")
    public ResponseEntity<EntregaDto> getEntrega(
            @Parameter(description = "Id de la entrega a buscar", required = true)
            @PathVariable Long idEntrega) {
        Entrega entrega = gestorEntregas.buscarEntregaPorId(idEntrega);
        return ResponseEntity.ok(new EntregaDto(entrega));
    }

    @Operation(
            summary = "Agregar una donación a una entrega",
            description = "Suma el id de una donación (administrada por el servicio de donaciones) a la carga de una entrega ya creada."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Donación agregada a la entrega"),
            @ApiResponse(responseCode = "400", description = "No existe una entrega con el id indicado")
    })
    @PostMapping("/{idEntrega}/donaciones")
    public ResponseEntity<Void> agregarDonacion(
            @Parameter(description = "Id de la entrega a la que se le agrega la donación", required = true)
            @PathVariable Long idEntrega,
            @RequestBody AgregarDonacionRequest request) {
        gestorEntregas.agregarDonacion(request.getIdDonacion(), idEntrega);
        return ResponseEntity.ok().build();
    }

    @Operation(
            summary = "Actualizar el estado de una entrega",
            description = "Agrega un nuevo estado al historial de la entrega (PENDIENTE, EN_TRASLADO, ENTREGADA o NO_RECIBIDA)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado correctamente"),
            @ApiResponse(responseCode = "400", description = "Id de entrega inexistente o estado inválido")
    })
    @PatchMapping("/{idEntrega}/estado")
    public ResponseEntity<Void> actualizarEstadoEntrega(
            @Parameter(description = "Id de la entrega a actualizar", required = true)
            @PathVariable Long idEntrega,
            @RequestBody ActualizarEstadoEntregaRequest request) {
        gestorEntregas.actualizarEstadoEntrega(idEntrega, request.getNuevoEstado());
        return ResponseEntity.ok().build();
    }

    @Operation(
            summary = "Registrar donaciones asignadas",
            description = "Recibe donaciones ya asignadas para traslado (volumen, altura, carga y dirección de destino) y las suma al pool interno que después se usa para generar las rutas."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Donaciones asignadas registradas correctamente")
    })
    @PostMapping("/donaciones-asignadas")
    public ResponseEntity<Void> agregarDonacionesAsignadas(
            @RequestBody AgregarDonacionesAsignadasRequest request) {
        gestorEntregas.agregarDonaciones(request.getDonaciones());
        return ResponseEntity.ok().build();
    }
}

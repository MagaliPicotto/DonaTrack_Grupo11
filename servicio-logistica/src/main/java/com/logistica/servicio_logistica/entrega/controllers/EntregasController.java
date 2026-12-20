package com.logistica.servicio_logistica.entrega.controllers;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.entrega.dto.EntregaRecibidaDto;
import com.logistica.servicio_logistica.entrega.dto.EntregaResumenDto;
import com.logistica.servicio_logistica.entrega.dto.FotosEntregaDto;
import com.logistica.servicio_logistica.entrega.dto.SeguimientoDto;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/entrega")
@Tag(name = "Entregas", description = "Confirmación y seguimiento del estado de las entregas.")
public class EntregasController {
    private static final Logger log = LoggerFactory.getLogger(EntregasController.class);
    private final GestorEntregas gestorEntregas;
    private final GestorRuta gestorRuta;

    public EntregasController(GestorEntregas gestorEntregas, GestorRuta gestorRuta) {
        this.gestorEntregas = gestorEntregas;
        this.gestorRuta = gestorRuta;
    }

    @Operation(summary = "Listar entregas",
            description = "Devuelve las entregas cuyo estado actual coincide con el filtro (PENDIENTE, EN_TRASLADO, ENTREGADA o NO_RECIBIDA). Sin filtro devuelve todas. Permite a los administradores revisar las no recibidas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado obtenido correctamente."),
        @ApiResponse(responseCode = "400", description = "El estado indicado no existe.")
    })
    @GetMapping
    public ResponseEntity<List<EntregaResumenDto>> listarEntregas(
            @Parameter(description = "Estado actual de la entrega.") @RequestParam(required = false) String estado) {
        List<Entrega> entregas;

        if (estado == null) {
            entregas = this.gestorEntregas.getEntregas();
        } else {
            try {
                entregas = this.gestorEntregas.buscarPorEstadoActual(Estado.valueOf(estado.toUpperCase()));
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().build();
            }
        }

        return ResponseEntity.ok(entregas.stream().map(EntregaResumenDto::new).toList());
    }

    @Operation(summary = "Seguimiento de las entregas de varias donaciones",
            description = "Recibe ids de donaciones separados por coma y devuelve el seguimiento de las que ya tienen entrega. Los ids sin entrega se omiten y los repetidos se informan una sola vez.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Seguimientos encontrados (puede ser una lista vacía)."),
        @ApiResponse(responseCode = "400", description = "No se enviaron ids o alguno no es un UUID válido.")
    })
    @GetMapping("/seguimiento")
    public ResponseEntity<List<SeguimientoDto>> obtenerSeguimientos(
            @Parameter(description = "Ids de donaciones separados por coma.") @RequestParam List<String> idsDonacion) {
        if (idsDonacion == null || idsDonacion.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        Set<UUID> ids = new LinkedHashSet<>();
        try {
            for (String id : idsDonacion) {
                ids.add(UUID.fromString(id.trim()));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }

        List<SeguimientoDto> seguimientos = new ArrayList<>();
        for (UUID id : ids) {
            Entrega entrega = this.gestorEntregas.buscarEntregaDeDonacion(id);
            if (entrega != null) {
                seguimientos.add(new SeguimientoDto(id, entrega));
            }
        }

        return ResponseEntity.ok(seguimientos);
    }

    @Operation(summary = "Confirmar recepción de una entrega",
            description = "Marca la entrega como ENTREGADA. La foto es opcional: si viene, se agrega a las fotos de la entrega. Las fotos también se pueden cargar después con /fotos.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Recepción confirmada."),
        @ApiResponse(responseCode = "404", description = "Entrega no encontrada."),
        @ApiResponse(responseCode = "409", description = "La entrega no está EN_TRASLADO o el camión todavía no llegó a esa parada.")
    })
    @PostMapping("{idEntrega}/recibida")
    public ResponseEntity<String> confirmarEntrega(
            @Parameter(description = "Id de la entrega.") @PathVariable String idEntrega,
            @RequestBody(required = false) EntregaRecibidaDto entregaRecibidaDto) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            log.warn("No se puede confirmar la entrega {}: no existe.", idEntrega);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        if (entrega.getEstadoActual() != Estado.EN_TRASLADO) {
            log.warn("No se puede confirmar la entrega {}: está en {}, no en traslado.", idEntrega, entrega.getEstadoActual());
            return ResponseEntity.status(HttpStatus.CONFLICT).body("La entrega no está en traslado.");
        }

        // Igual que la no recibida: solo cuando el camión ya llegó a esa entidad (el chofer pasó a esa parada o terminó).
        Ruta ruta = this.gestorRuta.rutaDeLaEntrega(idEntrega);
        if (ruta != null && !ruta.llegoA(idEntrega)) {
            log.warn("No se puede confirmar la entrega {}: el camión {} todavía no llegó a esa parada.",
                idEntrega, ruta.getPatenteCamion());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                "El camión todavía no llegó a esta entidad. Se puede confirmar cuando el chofer pase a esta parada.");
        }

        entrega.confirmarRecepcion();

        String foto = entregaRecibidaDto == null ? null : entregaRecibidaDto.getFoto();
        if (foto != null && !foto.isBlank()) {
            entrega.agregarFotos(List.of(foto));
        }

        this.gestorEntregas.guardarEntrega(entrega);
        log.info("Entrega {} confirmada como ENTREGADA. Con foto: {}.", idEntrega, foto != null && !foto.isBlank());

        return ResponseEntity.ok("Recepción confirmada.");
    }

    @Operation(summary = "Cargar fotos de una entrega",
            description = "Agrega fotos (rutas ya subidas) a una entrega ENTREGADA. Se puede llamar varias veces: las fotos se acumulan.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Fotos cargadas."),
        @ApiResponse(responseCode = "400", description = "La lista de fotos es obligatoria y no puede estar vacía."),
        @ApiResponse(responseCode = "404", description = "Entrega no encontrada."),
        @ApiResponse(responseCode = "409", description = "La entrega todavía no fue confirmada como ENTREGADA.")
    })
    @PostMapping("{idEntrega}/fotos")
    public ResponseEntity<String> cargarFotos(
            @Parameter(description = "Id de la entrega.") @PathVariable String idEntrega,
            @RequestBody(required = false) FotosEntregaDto fotosEntregaDto) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        if (fotosEntregaDto == null || fotosEntregaDto.fotos() == null || fotosEntregaDto.fotos().isEmpty()) {
            return ResponseEntity.badRequest().body("Se requiere al menos una foto.");
        }

        if (entrega.getEstadoActual() != Estado.ENTREGADA) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("La entrega todavía no fue confirmada como entregada.");
        }

        entrega.agregarFotos(fotosEntregaDto.fotos());
        this.gestorEntregas.guardarEntrega(entrega);

        return ResponseEntity.ok("Fotos cargadas.");
    }

    @Operation(summary = "Marcar una entrega como no recibida",
            description = "Registra que la entrega no fue recibida. Queda en NO_RECIBIDA hasta que un administrador la revise y la devuelva a PENDIENTE con /pendiente.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Entrega marcada como no recibida."),
        @ApiResponse(responseCode = "404", description = "Entrega no encontrada."),
        @ApiResponse(responseCode = "409", description = "La entrega no está EN_TRASLADO o el camión todavía no llegó a esa parada.")
    })
    @PostMapping("{idEntrega}/no-recibida")
    public ResponseEntity<String> noConfirmarEntrega(
            @Parameter(description = "Id de la entrega.") @PathVariable String idEntrega) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            log.warn("No se puede marcar como no recibida la entrega {}: no existe.", idEntrega);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        if (entrega.getEstadoActual() != Estado.EN_TRASLADO) {
            log.warn("No se puede marcar como no recibida la entrega {}: está en {}, no en traslado.", idEntrega, entrega.getEstadoActual());
            return ResponseEntity.status(HttpStatus.CONFLICT).body("La entrega no está en traslado.");
        }

        // Solo cuando el camión ya llegó a esa entidad (el chofer pasó a esa parada o terminó): antes todavía no fue.
        Ruta ruta = this.gestorRuta.rutaDeLaEntrega(idEntrega);
        if (ruta != null && !ruta.llegoA(idEntrega)) {
            log.warn("No se puede marcar como no recibida la entrega {}: el camión {} todavía no llegó a esa parada.",
                idEntrega, ruta.getPatenteCamion());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                "El camión todavía no llegó a esta entidad. Se puede informar cuando el chofer pase a esta parada.");
        }

        entrega.marcarComoNoRecibida();
        this.gestorEntregas.guardarEntrega(entrega);
        log.info("Entrega {} marcada como NO_RECIBIDA.", idEntrega);
        return ResponseEntity.ok("Entrega marcada como no recibida.");
    }

    @Operation(summary = "Volver a marcar una entrega como pendiente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Entrega marcada como pendiente."),
        @ApiResponse(responseCode = "404", description = "Entrega no encontrada.")
    })
    @PostMapping("{idEntrega}/pendiente")
    public ResponseEntity<String> marcarEntregaComoPendiente(
            @Parameter(description = "Id de la entrega.") @PathVariable String idEntrega) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            log.warn("No se puede volver a pendiente la entrega {}: no existe.", idEntrega);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        Estado estadoAnterior = entrega.getEstadoActual();
        entrega.marcarComoPendiente();
        this.gestorEntregas.guardarEntrega(entrega);
        log.info("Entrega {} vuelve a PENDIENTE (estaba en {}).", idEntrega, estadoAnterior);
        return ResponseEntity.ok("Entrega marcada como pendiente.");
    }
}

package com.logistica.servicio_logistica.donacionAsignada.controllers;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.donacionAsignada.jobs.inicializadorCargaDonaciones;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;
import com.logistica.servicio_logistica.entrega.dto.EntregaGeneradaDto;
import com.logistica.servicio_logistica.entrega.dto.SeguimientoDto;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/donaciones")
@Tag(name = "Donaciones asignadas", description = "Recepción de donaciones ya asignadas, pendientes de agrupar en entregas.")
public class DonacionAsignadaController {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DonacionAsignadaController.class);
    private final GestorDonaciones gestorDonaciones;
    private final GestorEntregas gestorEntregas;
    private final inicializadorCargaDonaciones inicializadorCargaDonaciones;
    private final GestorRuta gestorRuta;

    public DonacionAsignadaController(
        GestorDonaciones gestorDonaciones,
        GestorEntregas gestorEntregas,
        inicializadorCargaDonaciones inicializadorCargaDonaciones,
        GestorRuta gestorRuta
    ) {
        this.gestorDonaciones = gestorDonaciones;
        this.gestorEntregas = gestorEntregas;
        this.inicializadorCargaDonaciones = inicializadorCargaDonaciones;
        this.gestorRuta = gestorRuta;
    }

    @Operation(summary = "Generar entregas",
            description = "Ejecuta a mano el job diario: agrupa por dirección las donaciones pendientes y crea una entrega por dirección.")
    @ApiResponse(responseCode = "200", description = "Entregas creadas en esta ejecución (vacío si no había donaciones pendientes).")
    @PostMapping("/generar-entregas")
    public ResponseEntity<List<EntregaGeneradaDto>> ejecutarCargaDonaciones() {
        List<EntregaGeneradaDto> entregas = inicializadorCargaDonaciones.ejecutarCargaDonaciones().stream()
            .map(EntregaGeneradaDto::new)
            .toList();

        return ResponseEntity.ok(entregas);
    }

    @Operation(summary = "Registrar una donación asignada",
            description = "Encola una donación para ser agrupada por dirección y despachada en la próxima carga de entregas (job diario). Geocodifica la dirección al registrarla.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Donación registrada correctamente."),
        @ApiResponse(responseCode = "422", description = "No se pudieron obtener las coordenadas para la dirección informada.")
    })
    
    @PostMapping
    public ResponseEntity<String> agregarDonacion(@RequestBody DonacionAsignada donacion) {
        try {
            gestorDonaciones.agregarDonacion(donacion);
        } catch (IllegalStateException e) {
            log.warn("Donación {} rechazada: no se pudo geocodificar la dirección.", donacion.getId());
            return ResponseEntity.unprocessableEntity().body(e.getMessage());
        }
        log.info("Donación {} registrada como pendiente de entrega.", donacion.getId());

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Seguimiento de la entrega de una donación",
            description = "Devuelve el estado de la entrega que lleva la donación, el camión, la fecha y la dirección de entrega, cómo va el recorrido respecto de esa parada y el chofer. Mientras no se entregó, si ya está en una ruta (sin salir o en camino), la fecha es el día de esa ruta y, si todavía no salió, el camión es el de la ruta. Si hay varias entregas, informa la de estado más reciente.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Seguimiento encontrado."),
        @ApiResponse(responseCode = "404", description = "La donación todavía no tiene una entrega.")
    })
    @GetMapping("/{idDonacion}/seguimiento")
    public ResponseEntity<SeguimientoDto> obtenerSeguimiento(
            @Parameter(description = "Id de la donación.") @PathVariable UUID idDonacion) {
        Entrega entrega = gestorEntregas.buscarEntregaDeDonacion(idDonacion);

        if (entrega == null) {
            return ResponseEntity.notFound().build();
        }

        // En una ruta y sin entregar (sin salir o en camino): se informa el día de la ruta y, si la entrega todavía no
        // tiene camión (no salió), el de la ruta. En traslado, además, si el camión ya llegó a la parada.
        boolean enTraslado = entrega.getEstadoActual() == Estado.EN_TRASLADO;
        boolean enRuta = enTraslado || (entrega.getEstadoActual() == Estado.PENDIENTE && entrega.isEnrutada());
        boolean terminada = entrega.getEstadoActual() == Estado.ENTREGADA || entrega.getEstadoActual() == Estado.NO_RECIBIDA;
        Ruta ruta = enRuta || terminada ? gestorRuta.rutaDeLaEntrega(entrega.getId()) : null;
        String patente = entrega.getPatenteCamion() != null || ruta == null ? entrega.getPatenteCamion() : ruta.getPatenteCamion();
        LocalDate fecha = entrega.getFechaEntrega() != null || ruta == null ? entrega.getFechaEntrega() : ruta.getFecha();
        Boolean camionLlego = enTraslado ? (ruta == null || ruta.llegoA(entrega.getId())) : null;
        // El recorrido solo mientras no se entregó; el chofer también después (quién la llevó).
        String recorrido = enRuta && ruta != null ? ruta.recorridoPara(entrega.getId()) : null;
        String idChofer = ruta == null ? null : ruta.getIdChofer();
        return ResponseEntity.ok(new SeguimientoDto(idDonacion, entrega.getId(), entrega.getEstadoActual(), patente,
            fecha, camionLlego, recorrido, idChofer, entrega.getDireccionEntrega()));
    }

    @Operation(summary = "Consultar qué donaciones ya están listas para entregar",
            description = "Devuelve los ids de todas las donaciones asignadas que ya forman parte de una ruta generada.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Consulta realizada correctamente.")
    })
    @GetMapping("/listas-para-entrega")
    public ResponseEntity<List<UUID>> buscarDonacionesListasParaEntrega() {
        // Solo las que tienen ruta y todavía no salieron: las ya iniciadas o entregadas no están "listas para entregar".
        List<UUID> ids = gestorEntregas.buscarEntregasEnrutadas().stream()
            .filter(entrega -> entrega.getEstadoActual() == Estado.PENDIENTE)
            .flatMap(entrega -> entrega.getCarga().stream())
            .map(donacion -> donacion.getId())
            .toList();

        return ResponseEntity.ok(ids);
    }
}
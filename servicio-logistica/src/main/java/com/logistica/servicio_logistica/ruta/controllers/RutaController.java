package com.logistica.servicio_logistica.ruta.controllers;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.dto.RutaDelDiaDto;
import com.logistica.servicio_logistica.ruta.dto.RutaDto;
import com.logistica.servicio_logistica.ruta.services.ConsultaRutasDelDia;
import com.logistica.servicio_logistica.ruta.jobs.InicializadorParaGenerador;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/ruta")
@Tag(name = "Rutas", description = "Consulta e inicio de las rutas de reparto generadas para cada camión.")
public class RutaController {
    private static final Logger log = LoggerFactory.getLogger(RutaController.class);
    private final GestorRuta gestorRuta;
    private final InicializadorParaGenerador inicializadorParaGenerador;
    private final GestorEntregas gestorEntregas;
    private final ConsultaRutasDelDia consultaRutasDelDia;

    public RutaController(GestorRuta gestorRuta, InicializadorParaGenerador inicializadorParaGenerador, GestorEntregas gestorEntregas,
            ConsultaRutasDelDia consultaRutasDelDia) {
        this.gestorRuta = gestorRuta;
        this.inicializadorParaGenerador = inicializadorParaGenerador;
        this.gestorEntregas = gestorEntregas;
        this.consultaRutasDelDia = consultaRutasDelDia;
    }

    @Operation(summary = "Detalle de una ruta",
            description = "La ruta de un camión ya armada: ubicación, paradas en orden con dirección y estado, y quién la inició.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ruta encontrada."),
        @ApiResponse(responseCode = "404", description = "No existe una ruta para ese camión en esa fecha.")
    })
    @GetMapping("/detalle")
    public ResponseEntity<RutaDelDiaDto> obtenerDetalle(
            @Parameter(description = "Patente del camión.") @RequestParam String patente,
            @Parameter(description = "Fecha de la ruta (yyyy-MM-dd).") @RequestParam LocalDate fecha) {
        RutaDelDiaDto ruta = consultaRutasDelDia.rutaDe(patente, fecha);
        return ruta == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(ruta);
    }

    @Operation(summary = "Reasignar el chofer de una ruta",
            description = "Pasa la ruta a otro chofer (por ejemplo, si el que la inició no puede terminarla).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ruta reasignada."),
        @ApiResponse(responseCode = "404", description = "No existe una ruta para ese camión en esa fecha.")
    })
    @org.springframework.web.bind.annotation.PatchMapping("/chofer")
    public ResponseEntity<String> reasignarChofer(
            @Parameter(description = "Patente del camión.") @RequestParam String patente,
            @Parameter(description = "Fecha de la ruta (yyyy-MM-dd).") @RequestParam LocalDate fecha,
            @Parameter(description = "Chofer al que se pasa la ruta.") @RequestParam String idChofer) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);
        if (ruta == null) {
            log.warn("No se puede reasignar: no hay ruta para el camión {} en la fecha {}.", patente, fecha);
            return ResponseEntity.notFound().build();
        }
        gestorRuta.reasignar(ruta, idChofer);
        return ResponseEntity.ok("Ruta reasignada.");
    }

    @Operation(summary = "Rutas del día",
            description = "Todas las rutas de una fecha ya armadas: ubicación de cada camión y sus paradas en orden, "
                + "con dirección (y coordenadas), estado de la entrega y donaciones. Sin rutas devuelve una lista vacía.")
    @ApiResponse(responseCode = "200", description = "Rutas de la fecha, ordenadas por patente.")
    @GetMapping("/del-dia")
    public ResponseEntity<List<RutaDelDiaDto>> obtenerRutasDelDia(
            @Parameter(description = "Fecha de las rutas (yyyy-MM-dd).") @RequestParam LocalDate fecha) {
        return ResponseEntity.ok(consultaRutasDelDia.rutasDelDia(fecha));
    }

    @Operation(summary = "Generar rutas",
            description = "Ejecuta a mano el job diario: reparte las entregas pendientes entre los camiones disponibles.")
    @ApiResponse(responseCode = "200", description = "Rutas creadas en esta ejecución (vacío si no había entregas pendientes o camiones disponibles).")
    @PostMapping("/generar")
    public ResponseEntity<List<RutaDto>> ejecutarGeneracionDeRutas() {
        List<RutaDto> rutas = inicializadorParaGenerador.ejecutarGeneracionDeRutas().stream()
            .map(RutaDto::new)
            .toList();

        return ResponseEntity.ok(rutas);
    }

    @Operation(summary = "Obtener la ruta de un camión", description = "Devuelve la ruta generada para un camión en una fecha determinada.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ruta encontrada."),
        @ApiResponse(responseCode = "404", description = "No existe una ruta para ese camión en esa fecha.")
    })
    @GetMapping("/")
    public ResponseEntity<RutaDto> obtenerRuta(
            @Parameter(description = "Patente del camión.") @RequestParam String patente,
            @Parameter(description = "Fecha de la ruta (yyyy-MM-dd).") @RequestParam LocalDate fecha) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(new RutaDto(ruta));
    }

    @Operation(summary = "Obtener la próxima entrega de la ruta", description = "Devuelve la siguiente entrega pendiente de la ruta y avanza el puntero de progreso.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Siguiente entrega devuelta."),
        @ApiResponse(responseCode = "204", description = "La ruta existe, pero no quedan más entregas por recorrer."),
        @ApiResponse(responseCode = "404", description = "No existe la ruta.")
    })
    
    @GetMapping("/siguiente")
    public ResponseEntity<Entrega> obtenerSiguienteDireccion(
            @Parameter(description = "Patente del camión.") @RequestParam String patente,
            @Parameter(description = "Fecha de la ruta (yyyy-MM-dd).") @RequestParam LocalDate fecha,
            @Parameter(description = "Chofer que la consulta (lo informa el broker).") @RequestParam(required = false) String idChofer) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta == null) {
            log.warn("Siguiente parada pedida sin ruta: camión {}, fecha {}.", patente, fecha);
            return ResponseEntity.notFound().build();
        }
        if (!ruta.laPuedeSeguir(idChofer)) {
            log.warn("Siguiente parada rechazada: la ruta del camión {} ({}) la sigue otro chofer. Chofer que la pidió: {}.",
                patente, fecha, idChofer);
            return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT).build();
        }

        String siguienteEntrega = ruta.obtenerProximaEntregaId();//id de prox entrega

        if (siguienteEntrega == null) {
        log.info("Siguiente parada pedida: el camión {} ({}) no tiene más paradas.", patente, fecha);
        return ResponseEntity.noContent().build();
        }
        log.info("Siguiente parada pedida. Camión {}, fecha {}, parada número {}, entrega {}.",
            patente, fecha, ruta.getProximaEntrega(), siguienteEntrega);

        gestorRuta.agregarRuta(ruta); 

        // Buscamos el objeto Entrega completo usando el gestor
        Entrega entrega = gestorEntregas.buscarEntregaPorId(siguienteEntrega);

        if (entrega == null) {
            log.warn("La parada del camión {} ({}) apunta a la entrega {}, que no existe.", patente, fecha, siguienteEntrega);
            return ResponseEntity.notFound().build();
        }


        return ResponseEntity.ok(entrega);
    }

    @Operation(summary = "Iniciar una ruta", description = "Marca todas las entregas de la ruta como EN_TRASLADO.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Ruta iniciada correctamente."),
        @ApiResponse(responseCode = "404", description = "No existe una ruta para ese camión en esa fecha.")
    })
    @PostMapping("/iniciar")
    public ResponseEntity<String> iniciarRuta(
            @Parameter(description = "Patente del camión.") @RequestParam String patente,
            @Parameter(description = "Fecha de la ruta (yyyy-MM-dd).") @RequestParam LocalDate fecha,
            @Parameter(description = "Chofer que la inicia (lo informa el broker a partir del token).")
                @RequestParam(required = false) String idChofer) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta == null) {
            log.warn("No se puede iniciar: no hay ruta para el camión {} en la fecha {}.", patente, fecha);
            return ResponseEntity.notFound().build();
        }

        try {
            gestorRuta.iniciar(ruta, idChofer);
        } catch (IllegalStateException e) {
            log.warn("Inicio de ruta rechazado. Camión {}, fecha {}, chofer {}: {}", patente, fecha, idChofer, e.getMessage());
            return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT).body(e.getMessage());
        }

        gestorRuta.agregarRuta(ruta); //guardamos los cambios de la ruta

        return ResponseEntity.ok("Ruta iniciada correctamente.");
    }

    @Operation(summary = "Finalizar el recorrido de una ruta",
            description = "El chofer avisa que terminó el recorrido, después de pasar por la última parada. Las entregas no cambian: cada entidad confirma o informa que no recibió.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Recorrido finalizado."),
        @ApiResponse(responseCode = "404", description = "No existe una ruta para ese camión en esa fecha."),
        @ApiResponse(responseCode = "409", description = "La ruta no se inició, la sigue otro chofer o quedan paradas por recorrer.")
    })
    @PostMapping("/finalizar")
    public ResponseEntity<String> finalizarRuta(
            @Parameter(description = "Patente del camión.") @RequestParam String patente,
            @Parameter(description = "Fecha de la ruta (yyyy-MM-dd).") @RequestParam LocalDate fecha,
            @Parameter(description = "Chofer que la finaliza (lo informa el broker a partir del token).")
                @RequestParam(required = false) String idChofer) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);
        if (ruta == null) {
            log.warn("No se puede finalizar: no hay ruta para el camión {} en la fecha {}.", patente, fecha);
            return ResponseEntity.notFound().build();
        }
        try {
            gestorRuta.finalizar(ruta, idChofer);
        } catch (IllegalStateException e) {
            log.warn("Finalización de recorrido rechazada. Camión {}, fecha {}, chofer {}: {}", patente, fecha, idChofer, e.getMessage());
            return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT).body(e.getMessage());
        }
        return ResponseEntity.ok("Recorrido finalizado.");
    }
}

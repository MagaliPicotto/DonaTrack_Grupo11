package com.logistica.servicio_logistica.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.dto.EntregaDto;
import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.models.Ruta;
import com.logistica.servicio_logistica.request.ActualizarEstadoEntregaRequest;
import com.logistica.servicio_logistica.service.GestorRuta;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Rutas", description = "Generación y seguimiento de las rutas de reparto")
@RestController
@RequestMapping("/rutas")
public class RutasController {

    private final GestorRuta gestorRuta;

    public RutasController(GestorRuta gestorRuta) {
        this.gestorRuta = gestorRuta;
    }

    @Operation(
            summary = "Listar todas las rutas",
            description = "Devuelve todas las rutas generadas, hayan sido iniciadas o no."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de rutas obtenido correctamente")
    })
    @GetMapping
    public ResponseEntity<List<Ruta>> getRutas() {
        return ResponseEntity.ok(gestorRuta.getRutas());
    }

    @Operation(
            summary = "Listar las rutas del día",
            description = "Devuelve únicamente las rutas que ya fueron iniciadas (camión en traslado)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de rutas del día obtenido correctamente")
    })
    @GetMapping("/del-dia")
    public ResponseEntity<List<Ruta>> getRutasDelDia() {
        return ResponseEntity.ok(gestorRuta.getRutasDelDia());
    }

    // No hay endpoint para generar rutas a pedido: GestorRuta.generarRutas()
    // se dispara solo, de madrugada, junto con GestorEntregas.crearEntregas()
    // (ver GestorRuta.generarEnviosYRutasNocturnas()).

    @Operation(
            summary = "Iniciar la ruta de un camión",
            description = "Marca en traslado (EN_TRASLADO) todas las entregas de la ruta asociada al camión con la patente indicada "
                    + "y devuelve el primer destino que le corresponde al transportista."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ruta iniciada, se devuelve el primer destino"),
            @ApiResponse(responseCode = "204", description = "Ruta iniciada pero no tiene entregas"),
            @ApiResponse(responseCode = "400", description = "No existe una ruta para la patente indicada")
    })
    @PostMapping("/{patente}/iniciar")
    public ResponseEntity<EntregaDto> iniciarRuta(
            @Parameter(description = "Patente del camión cuya ruta se quiere iniciar", required = true)
            @PathVariable String patente) {
        Entrega primerDestino = gestorRuta.iniciarRuta(patente);
        if (primerDestino == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(new EntregaDto(primerDestino));
    }

    @Operation(
            summary = "Obtener la próxima entrega de una ruta",
            description = "Devuelve la siguiente entrega pendiente o en traslado dentro de una ruta, según su posición (índice) en el listado de rutas."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Próxima entrega encontrada"),
            @ApiResponse(responseCode = "204", description = "La ruta no tiene entregas pendientes"),
            @ApiResponse(responseCode = "400", description = "No existe una ruta con el id indicado")
    })
    @GetMapping("/{idRuta}/proxima-entrega")
    public ResponseEntity<EntregaDto> proximaEntrega(
            @Parameter(description = "Id (índice) de la ruta a consultar", required = true)
            @PathVariable int idRuta) {
        Entrega entrega = gestorRuta.proximaEntrega(idRuta);
        if (entrega == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(new EntregaDto(entrega));
    }

    @Operation(
            summary = "Informar el resultado de una entrega y obtener la próxima",
            description = "Pensado para la app del transportista: registra si la entrega se concretó (ENTREGADA) o no (NO_RECIBIDA) "
                    + "y devuelve en la misma respuesta la próxima entrega pendiente de la ruta."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resultado registrado, se devuelve la próxima entrega"),
            @ApiResponse(responseCode = "204", description = "Resultado registrado, no quedan más entregas en la ruta"),
            @ApiResponse(responseCode = "400", description = "Id de ruta o de entrega inexistente, o estado inválido")
    })
    @PostMapping("/{idRuta}/entregas/{idEntrega}/resultado")
    public ResponseEntity<EntregaDto> informarResultadoEntrega(
            @Parameter(description = "Id (índice) de la ruta que está haciendo el transportista", required = true)
            @PathVariable int idRuta,
            @Parameter(description = "Id de la entrega que se acaba de intentar", required = true)
            @PathVariable Long idEntrega,
            @RequestBody ActualizarEstadoEntregaRequest request) {
        Entrega proximaEntrega = gestorRuta.informarResultadoEntrega(idRuta, idEntrega, request.getNuevoEstado());
        if (proximaEntrega == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(new EntregaDto(proximaEntrega));
    }
}

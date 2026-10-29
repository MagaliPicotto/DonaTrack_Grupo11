package com.donaciones.serviciodonacionesydonantes.donaciones.controller;

import java.util.UUID;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienUsable;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.ConfirmarEntregaRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.EntregaFallidaRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.IdsDonacionesRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.jobs.ConsultorRutasListas;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnTraslado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.ListoParaEntregar;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.BienResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionRegistradaResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.RegistrarDonacionRequest;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
public class DonacionesController {

    private final GestorDonaciones gestorDonaciones;
    private final DonanteService donanteService;
    private final GestorCategoria gestorCategoria;
    private final GestorAsignacion gestorAsignacion;
    private final ConsultorRutasListas consultorRutasListas;

    public DonacionesController(
        GestorDonaciones gestorDonaciones,
        DonanteService donanteService,
        GestorCategoria gestorCategoria,
        GestorAsignacion gestorAsignacion,
        ConsultorRutasListas consultorRutasListas
    ) {
        this.gestorDonaciones = gestorDonaciones;
        this.donanteService = donanteService;
        this.gestorCategoria = gestorCategoria;
        this.gestorAsignacion = gestorAsignacion;
        this.consultorRutasListas = consultorRutasListas;
    }

    @PostMapping("/donaciones-independientes/marcar-listas-para-entregar")
    public ResponseEntity<List<UUID>> consultarRutasListas() {
        return ResponseEntity.ok(consultorRutasListas.consultarRutasListas());
    }

    @PostMapping("/donantes/{idDonante}/donaciones")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Donación con bienes", value = SwaggerExamples.REGISTRAR_DONACION)
    ))
    public ResponseEntity<DonacionRegistradaResponse> registrarDonacion(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID idDonante,
        @RequestBody RegistrarDonacionRequest request
    ) {
        Donante donante = donanteService.buscarPorId(idDonante);
        Donacion donacion = construirDonacion(request);
        donacion.setDonante(donante);
        gestorDonaciones.agregarDonacion(donacion);
        // agregarDonacion actualiza ultimaInteraccion y limpia notificadoPorInactividad: hay que persistirlo.
        donanteService.guardar(donante);

        List<DonacionResponse> donacionesIndependientes = donacion.getSegmentaciones().stream()
            .map(segmento -> construirRespuestaDonacion(segmento, idDonante))
            .toList();
        DonacionRegistradaResponse respuesta = new DonacionRegistradaResponse(
            donacion.getId(),
            idDonante,
            donacion.getDescripcion(),
            construirRespuestaBienes(donacion.getBienes()),
            donacionesIndependientes
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(respuesta);
    }

    @GetMapping("/donantes/{idDonante}/donaciones-independientes")
    public List<DonacionResponse> getDonaciones(
        @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID idDonante,
        @Parameter(example = "2026-01-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
        @Parameter(example = "2026-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta
    ) {
        Donante donante = donanteService.buscarPorId(idDonante);
        return gestorDonaciones.obtenerDonacionesIndependientes(donante, fechaDesde, fechaHasta).stream()
            .map(donacion -> construirRespuestaDonacion(donacion, idDonante))
            .toList();
    }

    @GetMapping("/personas/{tipoDocumento}/{documento}/donaciones-independientes")
    public List<DonacionResponse> getDonacionesPorDocumento(
        @Parameter(example = "DNI") @PathVariable TipoDocumento tipoDocumento,
        @Parameter(example = "40111222") @PathVariable String documento,
        @Parameter(example = "2026-01-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
        @Parameter(example = "2026-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta
    ) {
        Documento documentoPersona = new Documento(tipoDocumento, documento);
        return gestorDonaciones.obtenerDonacionesIndependientesPersona(
                documentoPersona,
                fechaDesde,
                fechaHasta
            ).stream()
            .map(donacion -> construirRespuestaDonacion(
                donacion,
                donacion.getDonacion() == null || donacion.getDonacion().getDonante() == null
                    ? null
                    : donacion.getDonacion().getDonante().getId()
            ))
            .toList();
    }

    @GetMapping("/donaciones-independientes/{id}")
    public DonacionResponse getDonacionIndependiente(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);
        UUID idDonante = donacion.getDonacion() == null || donacion.getDonacion().getDonante() == null
            ? null
            : donacion.getDonacion().getDonante().getId();

        return construirRespuestaDonacion(donacion, idDonante);
    }

    @PatchMapping("/donaciones-independientes/{id}/vencida")
    public ResponseEntity<Void> marcarVencida(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

        if (!(donacion.estadoActual() instanceof EnDeposito enDeposito)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La donación no está en depósito.");
        }

        enDeposito.marcarVencido(donacion);
        gestorDonaciones.guardar(donacion);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/donaciones-independientes/en-traslado")
    public ResponseEntity<Void> iniciarTraslado(@RequestBody IdsDonacionesRequest request) {
        for (UUID id : request.ids()) {
            DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof ListoParaEntregar listoParaEntregar) {
                listoParaEntregar.iniciarTraslado(donacion);
                gestorDonaciones.guardar(donacion);
            }
        }

        return ResponseEntity.ok().build();
    }

    @PatchMapping("/donaciones-independientes/entregadas")
    public ResponseEntity<Void> confirmarEntrega(@RequestBody ConfirmarEntregaRequest request) {
        for (UUID id : request.ids()) {
            DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                EstadoDonacion nuevoEstado = enTraslado.confirmarEntrega(donacion, request.patenteCamion());
                gestorAsignacion.buscarAsignacionPorDonacion(id)
                    .ifPresent(asignacion -> asignacion.notificarEntrega(nuevoEstado.getFechaCambio(), request.patenteCamion()));
                gestorDonaciones.guardar(donacion);
            }
        }

        return ResponseEntity.ok().build();
    }

    @PatchMapping("/donaciones-independientes/entrega-fallida")
    public ResponseEntity<Void> marcarEntregaFallida(@RequestBody EntregaFallidaRequest request) {
        for (UUID id : request.ids()) {
            DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                // La fila de entrega fallida se inserta antes de reemplazar el estado en memoria.
                if (enTraslado.marcarEntregaFallida(donacion, request.justificacion()) instanceof EntregaFallida entregaFallida) {
                    gestorDonaciones.guardar(donacion);
                    entregaFallida.retornarAsignado(donacion);
                }
                gestorAsignacion.buscarAsignacionPorDonacion(id)
                    .ifPresent(asignacion -> asignacion.notificarEntregaFallida(request.justificacion()));
                gestorDonaciones.guardar(donacion);
            }
        }

        return ResponseEntity.ok().build();
    }

    private Donacion construirDonacion(RegistrarDonacionRequest request) {
        PersonaHumana representante = null;
        if (request.representante() != null) {
            representante = donanteService.buscarRepresentantePorDocumento(
                request.representante().tipoDocumento(),
                request.representante().numeroDocumento()
            );
            if (representante == null) {
                throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No existe una persona humana o representante con el documento indicado"
                );
            }
        }

        List<Bien> bienes = request.bienes() == null
            ? new ArrayList<>()
            : request.bienes().stream().map(this::construirBien).toList();

        return new Donacion(
            null,
            representante,
            request.descripcion(),
            bienes,
            new ArrayList<>()
        );
    }

    private Bien construirBien(RegistrarDonacionRequest.BienRequest bienRequest) {
        Subcategoria subcategoria = gestorCategoria.buscarSubcategoriaPorNombre(bienRequest.subcategoria());
        validarCantidad(subcategoria, bienRequest.cantidad());

        return switch (bienRequest.tipoBien()) {
            case PERECEDERO -> new BienPerecedero(
                subcategoria,
                bienRequest.descripcion(),
                bienRequest.cantidad(),
                bienRequest.rutaFoto(),
                bienRequest.fechaVencimiento()
            );
            case USABLE -> new BienUsable(
                subcategoria,
                bienRequest.descripcion(),
                bienRequest.cantidad(),
                bienRequest.rutaFoto(),
                bienRequest.usado()
            );
        };
    }

    private void validarCantidad(Subcategoria subcategoria, Float cantidad) {
        if (cantidad == null || subcategoria == null || subcategoria.getUnidadMedida() == null
                || !subcategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La cantidad debe ser positiva y entera para la unidad UNIDAD"
            );
        }
    }

    private DonacionResponse construirRespuestaDonacion(DonacionIndependiente donacion, UUID idDonante) {
        Subcategoria subcategoria = donacion.getSubcategoria();
        String organizacionCuit = gestorAsignacion.buscarAsignacionPorDonacion(donacion.getId())
            .map(Asignacion::getEntidad)
            .map(entidad -> entidad.getPersonaJuridica().getDocumento().getDetalle())
            .orElse(null);

        return new DonacionResponse(
            donacion.getId(),
            idDonante,
            donacion.getDonacion() == null ? null : donacion.getDonacion().getDescripcion(),
            subcategoria == null ? null : subcategoria.getNombre(),
            donacion.cantidadTotal(),
            donacion.estadoActual() == null ? null : donacion.estadoActual().getClass().getSimpleName(),
            donacion.getFecha(),
            donacion.getFechaVencimiento(),
            organizacionCuit,
            construirRespuestaBienes(donacion.getBienes())
        );
    }

    private List<BienResponse> construirRespuestaBienes(List<Bien> bienes) {
        if (bienes == null) {
            return List.of();
        }

        return bienes.stream().map(this::construirRespuestaBien).toList();
    }

    private BienResponse construirRespuestaBien(Bien bien) {
        Subcategoria subcategoria = bien.getSubCategoria();
        LocalDate fechaVencimiento = bien instanceof BienPerecedero perecedero
            ? perecedero.getFechaVencimiento()
            : null;
        Boolean usado = bien instanceof BienUsable usable ? usable.getUsado() : null;

        return new BienResponse(
            bien instanceof BienPerecedero ? "PERECEDERO" : "USABLE",
            subcategoria == null ? null : subcategoria.getNombre(),
            subcategoria == null || subcategoria.getUnidadMedida() == null
                ? null
                : subcategoria.getUnidadMedida().name(),
            bien.getDescripcion(),
            bien.getCantidad(),
            bien.getRutaFoto(),
            fechaVencimiento,
            usado
        );
    }
}

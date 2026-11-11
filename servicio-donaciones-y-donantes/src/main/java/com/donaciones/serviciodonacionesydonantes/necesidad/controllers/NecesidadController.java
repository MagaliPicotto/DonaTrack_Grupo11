package com.donaciones.serviciodonacionesydonantes.necesidad.controllers;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.config.DeLaNecesidad;
import com.donaciones.serviciodonacionesydonantes.config.SoloAdminOServicio;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.response.NecesidadResponse;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.response.PeriodoResponse;
import com.donaciones.serviciodonacionesydonantes.necesidad.jobs.FinalizadorPeriodos;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/necesidades")
class NecesidadController {

    private static final String EJEMPLO_UUID = "3fa85f64-5717-4562-b3fc-2c963f66afa6";

    private final GestorNecesidades gestorNecesidades;
    private final FinalizadorPeriodos finalizadorPeriodos;

    public NecesidadController(GestorNecesidades gestorNecesidades, FinalizadorPeriodos finalizadorPeriodos) {
        this.gestorNecesidades = gestorNecesidades;
        this.finalizadorPeriodos = finalizadorPeriodos;
    }

    @SoloAdminOServicio
    @PostMapping("/finalizar-periodos")
    public ResponseEntity<Void> finalizarPeriodosCumplidos() {
        finalizadorPeriodos.finalizarPeriodosCumplidos();
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<NecesidadResponse>> listar(
            @RequestParam(required = false) Boolean activa,
            @RequestParam(required = false) Boolean satisfecha) {
        return ResponseEntity.ok(gestorNecesidades.listarNecesidades(activa, satisfecha).stream()
            .map(NecesidadResponse::de)
            .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<NecesidadResponse> obtener(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.obtenerNecesidad(id)));
    }

    @GetMapping("/recurrente/{id}/periodos")
    public ResponseEntity<List<PeriodoResponse>> historialPeriodos(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        return ResponseEntity.ok(gestorNecesidades.obtenerHistorialPeriodos(id).stream()
            .map(PeriodoResponse::de)
            .toList());
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICIO') or @personaActualService.esLaEntidad(authentication, #idEntidad)")
    @PostMapping("/recurrente/{idEntidad}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad recurrente", value = SwaggerExamples.NECESIDAD_RECURRENTE)
    ))
    public ResponseEntity<NecesidadResponse> crearRecurrente(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID idEntidad,
            @RequestBody NecesidadRecurrenteDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(NecesidadResponse.de(gestorNecesidades.crearNecesidad(dto, idEntidad)));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'SERVICIO') or @personaActualService.esLaEntidad(authentication, #idEntidad)")
    @PostMapping("/extraordinaria/{idEntidad}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad extraordinaria", value = SwaggerExamples.NECESIDAD_EXTRAORDINARIA)
    ))
    public ResponseEntity<NecesidadResponse> crearExtraordinaria(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID idEntidad,
            @RequestBody NecesidadExtraordinariaDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(NecesidadResponse.de(gestorNecesidades.crearNecesidad(dto, idEntidad)));
    }

    @DeLaNecesidad
    @PutMapping("/recurrente/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Modificar necesidad recurrente",
            value = SwaggerExamples.NECESIDAD_RECURRENTE_MODIFICACION)
    ))
    public ResponseEntity<NecesidadResponse> modificarRecurrente(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID id,
            @RequestBody ModificarNecesidadRecurrenteDto dto) {
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.modificarNecesidad(dto.conId(id))));
    }

    @DeLaNecesidad
    @PutMapping("/extraordinaria/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Modificar necesidad extraordinaria",
            value = SwaggerExamples.NECESIDAD_EXTRAORDINARIA_MODIFICACION)
    ))
    public ResponseEntity<NecesidadResponse> modificarExtraordinaria(
            @Parameter(example = "9b2c7e1a-4d3f-4f6e-8a51-0c1d2e3f4a5b") @PathVariable UUID id,
            @RequestBody ModificarNecesidadExtraordinariaDto dto) {
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.modificarNecesidad(dto.conId(id))));
    }

    /** Borrado lógico: la necesidad se desactiva, conserva su historial y se puede reactivar. */
    @DeLaNecesidad
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        gestorNecesidades.eliminarNecesidad(id);
        return ResponseEntity.noContent().build();
    }

    @DeLaNecesidad
    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<NecesidadResponse> reactivar(@Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        gestorNecesidades.reactivarNecesidad(id);
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.obtenerNecesidad(id)));
    }
}

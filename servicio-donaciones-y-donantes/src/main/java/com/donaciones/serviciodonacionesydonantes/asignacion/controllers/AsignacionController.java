package com.donaciones.serviciodonacionesydonantes.asignacion.controllers;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.asignacion.dto.AsignacionesPosiblesGeneradasDto;
import com.donaciones.serviciodonacionesydonantes.asignacion.dto.AsignarDTO;
import com.donaciones.serviciodonacionesydonantes.asignacion.dto.OpcionAsignacionResponse;
import com.donaciones.serviciodonacionesydonantes.asignacion.jobs.GeneradorAsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@Roles(Rol.ADMIN)
@RequestMapping("/asignaciones")
public class AsignacionController {
    private final GestorAsignacion gestorAsignacion;
    private final GeneradorAsignacionesPosibles generadorAsignacionesPosibles;

    public AsignacionController(
            GestorAsignacion gestorAsignacion,
            GeneradorAsignacionesPosibles generadorAsignacionesPosibles) {
        this.gestorAsignacion = gestorAsignacion;
        this.generadorAsignacionesPosibles = generadorAsignacionesPosibles;
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @PostMapping("/generar-posibles")
    public ResponseEntity<List<AsignacionesPosiblesGeneradasDto>> generarPosibles() {
        List<AsignacionesPosiblesGeneradasDto> generadas = generadorAsignacionesPosibles.generarAsignacionesPosibles().stream()
            .map(resultado -> AsignacionesPosiblesGeneradasDto.de(resultado.idDonacion(), resultado.opciones()))
            .toList();

        return ResponseEntity.ok(generadas);
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO})
    @GetMapping("/posibles/{idDonacion}")
    public ResponseEntity<List<OpcionAsignacionResponse>> getAsignacionesPosibles(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID idDonacion) {
        List<AsignacionPosible> posibles = gestorAsignacion.listarPosibles(idDonacion);

        if (posibles.isEmpty()) {
            throw new NoEncontradoException("No hay asignaciones posibles para la donación " + idDonacion);
        }

        return ResponseEntity.ok(posibles.stream().map(OpcionAsignacionResponse::de).toList());
    }

    @GetMapping("/realizadas")
    public ResponseEntity<List<Asignacion>> getAsignacionesRealizadas() {
        return ResponseEntity.ok(gestorAsignacion.listarRealizadas());
    }

    @PostMapping("/asignar")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Asignar donación", value = SwaggerExamples.ASIGNAR_DONACION)
    ))
    public ResponseEntity<Void> asignarDonacion(@RequestBody AsignarDTO asignarDTO) {
        gestorAsignacion.asignar(asignarDTO.idDonacion(), asignarDTO.idNecesidad());
        return ResponseEntity.ok().build();
    }
}

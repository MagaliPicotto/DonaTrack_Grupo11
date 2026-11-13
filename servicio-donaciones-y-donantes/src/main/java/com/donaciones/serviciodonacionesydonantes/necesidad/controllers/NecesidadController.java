package com.donaciones.serviciodonacionesydonantes.necesidad.controllers;

import com.donaciones.serviciodonacionesydonantes.autorizacion.services.VerificadorPropiedad;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Publico;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones.Roles;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.PaginaResponse;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.response.NecesidadResponse;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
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
    private final VerificadorPropiedad verificadorPropiedad;

    public NecesidadController(GestorNecesidades gestorNecesidades, FinalizadorPeriodos finalizadorPeriodos,
            VerificadorPropiedad verificadorPropiedad) {
        this.gestorNecesidades = gestorNecesidades;
        this.finalizadorPeriodos = finalizadorPeriodos;
        this.verificadorPropiedad = verificadorPropiedad;
    }

    @Roles(Rol.ADMIN)
    @PostMapping("/finalizar-periodos")
    public ResponseEntity<Void> finalizarPeriodosCumplidos() {
        finalizadorPeriodos.finalizarPeriodosCumplidos();
        return ResponseEntity.ok().build();
    }

    @Publico
    @GetMapping
    /**
     * Todas las necesidades del sistema, paginadas. "satisfecha" se calcula con las asignaciones (no es una
     * columna), por eso se filtra primero y se pagina después.
     */
    public PaginaResponse<NecesidadResponse> listar(
            @RequestParam(required = false) Boolean activa,
            @RequestParam(required = false) Boolean satisfecha,
            @Parameter(description = "Número de página, empieza en 0.") @RequestParam(defaultValue = "0") int pagina,
            @Parameter(description = "Elementos por página (1 a 100).") @RequestParam(defaultValue = "20") int tamanio) {
        PaginaResponse.validar(pagina, tamanio);
        List<Necesidad> filtradas = gestorNecesidades.listarNecesidades(activa, satisfecha);
        List<NecesidadResponse> contenido = filtradas.stream()
            .skip((long) pagina * tamanio)
            .limit(tamanio)
            .map(NecesidadResponse::de)
            .toList();
        return PaginaResponse.de(contenido, pagina, tamanio, filtradas.size());
    }

    @Publico
    @GetMapping("/{id}")
    public ResponseEntity<NecesidadResponse> obtener(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.obtenerNecesidad(id)));
    }

    @Publico
    @GetMapping("/recurrente/{id}/periodos")
    public ResponseEntity<List<PeriodoResponse>> historialPeriodos(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        return ResponseEntity.ok(gestorNecesidades.obtenerHistorialPeriodos(id).stream()
            .map(PeriodoResponse::de)
            .toList());
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO, Rol.ENTIDAD_BENEFICIARIA})
    @PostMapping("/recurrente/{idEntidad}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad recurrente", value = SwaggerExamples.NECESIDAD_RECURRENTE)
    ))
    public ResponseEntity<NecesidadResponse> crearRecurrente(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID idEntidad,
            @RequestBody NecesidadRecurrenteDto dto) {
        verificadorPropiedad.exigirEntidad(idEntidad);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(NecesidadResponse.de(gestorNecesidades.crearNecesidad(dto, idEntidad)));
    }

    @Roles({Rol.ADMIN, Rol.SERVICIO, Rol.ENTIDAD_BENEFICIARIA})
    @PostMapping("/extraordinaria/{idEntidad}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad extraordinaria", value = SwaggerExamples.NECESIDAD_EXTRAORDINARIA)
    ))
    public ResponseEntity<NecesidadResponse> crearExtraordinaria(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID idEntidad,
            @RequestBody NecesidadExtraordinariaDto dto) {
        verificadorPropiedad.exigirEntidad(idEntidad);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(NecesidadResponse.de(gestorNecesidades.crearNecesidad(dto, idEntidad)));
    }

    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @PutMapping("/recurrente/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Modificar necesidad recurrente",
            value = SwaggerExamples.NECESIDAD_RECURRENTE_MODIFICACION)
    ))
    public ResponseEntity<NecesidadResponse> modificarRecurrente(
            @Parameter(example = EJEMPLO_UUID) @PathVariable UUID id,
            @RequestBody ModificarNecesidadRecurrenteDto dto) {
        verificadorPropiedad.exigirEntidadDeNecesidad(id);
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.modificarNecesidad(dto.conId(id))));
    }

    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @PutMapping("/extraordinaria/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Modificar necesidad extraordinaria",
            value = SwaggerExamples.NECESIDAD_EXTRAORDINARIA_MODIFICACION)
    ))
    public ResponseEntity<NecesidadResponse> modificarExtraordinaria(
            @Parameter(example = "9b2c7e1a-4d3f-4f6e-8a51-0c1d2e3f4a5b") @PathVariable UUID id,
            @RequestBody ModificarNecesidadExtraordinariaDto dto) {
        verificadorPropiedad.exigirEntidadDeNecesidad(id);
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.modificarNecesidad(dto.conId(id))));
    }

    /** Borrado lógico: la necesidad se desactiva, conserva su historial y se puede reactivar. */
    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        verificadorPropiedad.exigirEntidadDeNecesidad(id);
        gestorNecesidades.eliminarNecesidad(id);
        return ResponseEntity.noContent().build();
    }

    @Roles({Rol.ADMIN, Rol.ENTIDAD_BENEFICIARIA})
    @PatchMapping("/{id}/reactivar")
    public ResponseEntity<NecesidadResponse> reactivar(@Parameter(example = EJEMPLO_UUID) @PathVariable UUID id) {
        verificadorPropiedad.exigirEntidadDeNecesidad(id);
        gestorNecesidades.reactivarNecesidad(id);
        return ResponseEntity.ok(NecesidadResponse.de(gestorNecesidades.obtenerNecesidad(id)));
    }
}

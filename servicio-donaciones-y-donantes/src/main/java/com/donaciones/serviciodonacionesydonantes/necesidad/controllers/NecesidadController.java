package com.donaciones.serviciodonacionesydonantes.necesidad.controllers;

import java.util.UUID;
import java.util.ArrayList;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.config.SwaggerExamples;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.jobs.FinalizadorPeriodosNecesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.PeriodoNecesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidadService;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;

@RestController
@RequestMapping("/necesidades")
class NecesidadController {

    private final GestorNecesidadService gestorNecesidades;
    private final GestorEntidadesBeneficiarias gestorEntidades;
    private final GestorCategoria gestorCategoria;
    private final FinalizadorPeriodosNecesidad finalizadorPeriodosNecesidad;

    public NecesidadController(
        GestorNecesidadService gestorNecesidades,
        GestorEntidadesBeneficiarias gestorEntidades,
        GestorCategoria gestorCategoria,
        FinalizadorPeriodosNecesidad finalizadorPeriodosNecesidad
    ) {
        this.gestorNecesidades = gestorNecesidades;
        this.gestorEntidades = gestorEntidades;
        this.gestorCategoria = gestorCategoria;
        this.finalizadorPeriodosNecesidad = finalizadorPeriodosNecesidad;
    }

    @PostMapping("/finalizar-periodos")
    public ResponseEntity<Void> finalizarPeriodosCumplidos() {
        finalizadorPeriodosNecesidad.finalizarPeriodosCumplidos();
        return ResponseEntity.ok().build();
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Necesidad> obtener(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        return ResponseEntity.ok(gestorNecesidades.obtenerNecesidad(id));
    }

    @PostMapping("/recurrente/{cuit}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad recurrente", value = SwaggerExamples.NECESIDAD_RECURRENTE)
    ))
    public ResponseEntity<Necesidad> crearRecurrente(
            @Parameter(example = "30555555555") @PathVariable String cuit,
            @RequestBody NecesidadRecurrenteDto dto) {
        if (dto.id() != null && gestorNecesidades.obtenerNecesidad(dto.id()) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        var subcategoria = gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria());
        validarCantidad(subcategoria, dto.cantidadSolicitada());
        PeriodoNecesidad periodoInicial = new PeriodoNecesidad(
            dto.inicioPeriodo(),
            dto.tipoPeriodo(),
            new ArrayList<>(),
            dto.cantidadSolicitada()
        );

        NecesidadRecurrente necesidad =  new NecesidadRecurrente(
            dto.id(),
            subcategoria,
            dto.descripcion(),
            periodoInicial
        );
        
        if (gestorNecesidades.crearNecesidad(cuit, necesidad) == null) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.status(201).body(necesidad);
    }

    @PostMapping("/extraordinaria/{cuit}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad extraordinaria", value = SwaggerExamples.NECESIDAD_EXTRAORDINARIA)
    ))
    public ResponseEntity<Necesidad> crearExtraordinaria(
            @Parameter(example = "30555555555") @PathVariable String cuit,
            @RequestBody NecesidadExtraordinariaDto dto) {

        var subcategoria = gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria());
        validarCantidad(subcategoria, dto.cantidadSolicitada());
        NecesidadExtraordinaria necesidad =  new NecesidadExtraordinaria(
            dto.id(),
            subcategoria,
            dto.descripcion(),                 
            dto.cantidadSolicitada(),
            new ArrayList<>(),
            dto.situacion()
        );
            
        if (gestorNecesidades.crearNecesidad(cuit, necesidad) == null) {
            return ResponseEntity.status(409).build();
        }
        return ResponseEntity.status(201).body(necesidad);
    }

    @PutMapping("/recurrente/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad recurrente", value = SwaggerExamples.NECESIDAD_RECURRENTE)
    ))
    public ResponseEntity<Void> modificarRecurrente(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody NecesidadRecurrenteDto dto) {
        if (gestorNecesidades.obtenerNecesidad(id) == null) {
            return ResponseEntity.notFound().build();
        }

        var subcategoria = gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria());
        validarCantidad(subcategoria, dto.cantidadSolicitada());
        PeriodoNecesidad periodoInicial = new PeriodoNecesidad(
            dto.inicioPeriodo(),
            dto.tipoPeriodo(),
            new ArrayList<>(),
            dto.cantidadSolicitada()
        );

        NecesidadRecurrente necesidadAcualizada =  new NecesidadRecurrente(
            dto.id(),
            subcategoria,
            dto.descripcion(),
            periodoInicial
        );
        
        gestorNecesidades.modificarNecesidadRecurrente(id, necesidadAcualizada);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/extraordinaria/{id}")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(name = "Necesidad extraordinaria", value = SwaggerExamples.NECESIDAD_EXTRAORDINARIA)
    ))
    public ResponseEntity<Void> modificarExtraordinaria(
            @Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id,
            @RequestBody NecesidadExtraordinariaDto dto) {
        if (gestorNecesidades.obtenerNecesidad(id) == null) {
            return ResponseEntity.notFound().build();
        }

        var subcategoria = gestorCategoria.buscarSubcategoriaPorNombre(dto.subcategoria());
        validarCantidad(subcategoria, dto.cantidadSolicitada());
        NecesidadExtraordinaria necesidadAcualizada =  new NecesidadExtraordinaria(
            dto.id(),
            subcategoria,
            dto.descripcion(),                 
            dto.cantidadSolicitada(),
            new ArrayList<>(),
            dto.situacion()
        );
        
        gestorNecesidades.modificarNecesidadExtraordinaria(id, necesidadAcualizada);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@Parameter(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") @PathVariable UUID id) {
        if (!gestorNecesidades.eliminarNecesidad(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    private void validarCantidad(com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria subcategoria,
            float cantidad) {
        if (subcategoria == null || subcategoria.getUnidadMedida() == null
                || !subcategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La cantidad debe ser positiva y entera para la unidad UNIDAD"
            );
        }
    }
}

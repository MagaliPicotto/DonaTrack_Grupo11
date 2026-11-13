package com.donatrack.incentivos.estadisticas.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.estadisticas.dto.EstadisticasSistemaResponse;
import com.donatrack.incentivos.estadisticas.service.GestorEstadisticasDonantes;

import com.donatrack.incentivos.autorizacion.anotaciones.Publico;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;

/** Información agregada para las personas administradoras: evolución general del sistema (E2). */
@RestController
@RequestMapping("/estadisticas/sistema")
public class EstadisticasSistemaController {

    private final GestorEstadisticasDonantes gestorEstadisticas;

    public EstadisticasSistemaController(GestorEstadisticasDonantes gestorEstadisticas) {
        this.gestorEstadisticas = gestorEstadisticas;
    }

    @Operation(summary = "Estadísticas del sistema",
        description = "Totales (donaciones, bienes, organizaciones ayudadas, donantes activos) y su evolución por período.")
    @Publico
    @GetMapping
    public EstadisticasSistemaResponse getEstadisticasSistema(
        @Parameter(example = "2026-01-01") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @Parameter(example = "2026-12-31") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
        @Parameter(description = "dia, semana o mes.") @RequestParam(defaultValue = "mes") String agrupacion
    ) {
        return gestorEstadisticas.getEstadisticasSistema(desde, hasta, agrupacion);
    }
}

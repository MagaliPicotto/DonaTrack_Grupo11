package com.donatrack.incentivos.estadisticas.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.estadisticas.dto.AnaliticaDonanteResponse;
import com.donatrack.incentivos.estadisticas.dto.ComparacionResponse;
import com.donatrack.incentivos.estadisticas.dto.EvolucionPeriodoResponse;
import com.donatrack.incentivos.estadisticas.service.GestorEstadisticasDonantes;

@RestController
@RequestMapping("/donantes/{idDonante}/estadisticas")
public class EstadisticasController {

    private final GestorEstadisticasDonantes gestorEstadisticasDonantes;

    public EstadisticasController(GestorEstadisticasDonantes gestorEstadisticasDonantes) {
        this.gestorEstadisticasDonantes = gestorEstadisticasDonantes;
    }

    @GetMapping
    public AnaliticaDonanteResponse getEstadisticasDonante(@PathVariable Long idDonante) {
        return gestorEstadisticasDonantes.getEstadisticasDonante(idDonante);
    }

    @GetMapping("/evolucion")
    public List<EvolucionPeriodoResponse> getEvolucion(
        @PathVariable Long idDonante,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
        @RequestParam(defaultValue = "mes") String agrupacion
    ) {
        return gestorEstadisticasDonantes.getEvolucion(idDonante, desde, hasta, agrupacion);
    }

    @GetMapping("/comparacion")
    public ComparacionResponse getComparacion(
        @PathVariable Long idDonante,
        @RequestParam String mesBase,
        @RequestParam int anioBase,
        @RequestParam String mesComparacion,
        @RequestParam int anioComparacion
    ) {
        return gestorEstadisticasDonantes.getComparacion(
            idDonante,
            mesBase,
            anioBase,
            mesComparacion,
            anioComparacion
        );
    }
}

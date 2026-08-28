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
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;

@RestController
@RequestMapping("/perfiles-incentivos/{tipoDocumento}/{documento}/estadisticas")
public class EstadisticasController {

    private final GestorEstadisticasDonantes gestorEstadisticasDonantes;

    public EstadisticasController(GestorEstadisticasDonantes gestorEstadisticasDonantes) {
        this.gestorEstadisticasDonantes = gestorEstadisticasDonantes;
    }

    @GetMapping
    public AnaliticaDonanteResponse getEstadisticasDonante(
        @PathVariable TipoDocumento tipoDocumento,
        @PathVariable String documento
    ) {
        return gestorEstadisticasDonantes.getEstadisticasDonante(new Documento(tipoDocumento, documento));
    }

    @GetMapping("/evolucion")
    public List<EvolucionPeriodoResponse> getEvolucion(
        @PathVariable TipoDocumento tipoDocumento,
        @PathVariable String documento,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
        @RequestParam(defaultValue = "mes") String agrupacion
    ) {
        return gestorEstadisticasDonantes.getEvolucion(new Documento(tipoDocumento, documento), desde, hasta, agrupacion);
    }

    @GetMapping("/comparacion")
    public ComparacionResponse getComparacion(
        @PathVariable TipoDocumento tipoDocumento,
        @PathVariable String documento,
        @RequestParam String mesBase,
        @RequestParam int anioBase,
        @RequestParam String mesComparacion,
        @RequestParam int anioComparacion
    ) {
        return gestorEstadisticasDonantes.getComparacion(
            new Documento(tipoDocumento, documento),
            mesBase,
            anioBase,
            mesComparacion,
            anioComparacion
        );
    }
}

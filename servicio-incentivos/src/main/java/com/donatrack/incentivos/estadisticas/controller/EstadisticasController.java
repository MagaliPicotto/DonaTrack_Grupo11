package com.donatrack.incentivos.estadisticas.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.donatrack.incentivos.seguridad.Permisos;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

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
@RequestMapping("/perfiles-incentivos/{idPersona}/estadisticas")
public class EstadisticasController {

    private final GestorEstadisticasDonantes gestorEstadisticasDonantes;

    public EstadisticasController(GestorEstadisticasDonantes gestorEstadisticasDonantes) {
        this.gestorEstadisticasDonantes = gestorEstadisticasDonantes;
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @GetMapping
    public AnaliticaDonanteResponse getEstadisticasDonante(
        @PathVariable UUID idPersona
    ) {
        return gestorEstadisticasDonantes.getEstadisticasDonante(idPersona);
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @GetMapping("/evolucion")
    public List<EvolucionPeriodoResponse> getEvolucion(
        @PathVariable UUID idPersona,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
        @RequestParam(defaultValue = "mes") String agrupacion
    ) {
        return gestorEstadisticasDonantes.getEvolucion(idPersona, desde, hasta, agrupacion);
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @GetMapping("/comparacion")
    public ComparacionResponse getComparacion(
        @PathVariable UUID idPersona,
        @RequestParam String mesBase,
        @RequestParam int anioBase,
        @RequestParam String mesComparacion,
        @RequestParam int anioComparacion
    ) {
        return gestorEstadisticasDonantes.getComparacion(
            idPersona,
            mesBase,
            anioBase,
            mesComparacion,
            anioComparacion
        );
    }
}

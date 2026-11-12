package com.donatrack.incentivos.misiones.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.donatrack.incentivos.seguridad.Permisos;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.misiones.dto.MisionDisponibleResponse;
import com.donatrack.incentivos.misiones.service.GestorMisionesService;

@RestController
@RequestMapping("/perfiles-incentivos/{idPersona}")
public class MisionesController {

    private final GestorMisionesService gestorMisionesService;

    public MisionesController(GestorMisionesService gestorMisionesService) {
        this.gestorMisionesService = gestorMisionesService;
    }

    @PreAuthorize(Permisos.SERVICIO)
    @PatchMapping("/mision-actual")
    public EstadoMisionActualResponse actualizarProgresoMisionActual(
        @PathVariable UUID idPersona
    ) {
        return gestorMisionesService.actualizarProgresoMisionActual(idPersona);
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @GetMapping("/misiones-disponibles")
    public List<MisionDisponibleResponse> getMisionesDisponibles(
        @PathVariable UUID idPersona
    ) {
        return gestorMisionesService.getMisionesDisponibles(idPersona).stream()
            .map(this::construirRespuestaMisionDisponible)
            .toList();
    }

    @PreAuthorize(Permisos.ADMIN_O_DONANTE_PROPIO)
    @GetMapping("/mision-actual")
    public EstadoMisionActualResponse getEstadoMisionActual(
        @PathVariable UUID idPersona
    ) {
        return gestorMisionesService.getEstadoMisionActual(idPersona);
    }

    private MisionDisponibleResponse construirRespuestaMisionDisponible(Mision mision) {
        return new MisionDisponibleResponse(
            mision.getDescripcion(),
            mision.getInsignia().getTextoDescriptivo(),
            mision.objetivo()
        );
    }
}

package com.donatrack.incentivos.misiones.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.misiones.dominio.EstadoMisionActual;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dto.MisionDisponibleResponse;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.misiones.service.GestorMisionesService;

@RestController
@RequestMapping("/donantes/{idDonante}/misiones")
public class MisionesController {

    private final GestorMisionesService gestorMisionesService;

    public MisionesController(GestorMisionesService gestorMisionesService) {
        this.gestorMisionesService = gestorMisionesService;
    }

    @PatchMapping("/actual")
    public EstadoMisionActualResponse actualizarEstadoMisionActual(@PathVariable Long idDonante) {
        return construirRespuestaEstado(gestorMisionesService.actualizarEstadoMisionActual(idDonante));
    }

    @GetMapping("/disponibles")
    public List<MisionDisponibleResponse> getMisionesDisponibles(@PathVariable Long idDonante) {
        return gestorMisionesService.getMisionesDisponibles(idDonante).stream()
            .map(this::construirRespuestaMisionDisponible)
            .toList();
    }

    @GetMapping("/actual")
    public EstadoMisionActualResponse getEstadoMisionActual(@PathVariable Long idDonante) {
        return construirRespuestaEstado(gestorMisionesService.getEstadoMisionActual(idDonante));
    }

    private EstadoMisionActualResponse construirRespuestaEstado(EstadoMisionActual estadoMisionActual) {
        return new EstadoMisionActualResponse(
            estadoMisionActual.getMision().getDescripcion(),
            estadoMisionActual.getMision().getInsignia().getTextoDescriptivo(),
            estadoMisionActual.getObjetivo(),
            estadoMisionActual.getProgresoActual(),
            estadoMisionActual.isCompletada()
        );
    }

    private MisionDisponibleResponse construirRespuestaMisionDisponible(Mision mision) {
        return new MisionDisponibleResponse(
            mision.getDescripcion(),
            mision.getInsignia().getTextoDescriptivo(),
            mision.objetivo()
        );
    }
}

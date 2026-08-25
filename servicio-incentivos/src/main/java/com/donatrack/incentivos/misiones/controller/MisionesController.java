package com.donatrack.incentivos.misiones.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.misiones.dto.MisionDisponibleResponse;
import com.donatrack.incentivos.misiones.service.GestorMisionesService;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;

@RestController
@RequestMapping("/misiones")
public class MisionesController {

    private final GestorMisionesService gestorMisionesService;

    public MisionesController(GestorMisionesService gestorMisionesService) {
        this.gestorMisionesService = gestorMisionesService;
    }

    @PatchMapping("/actual")
    public EstadoMisionActualResponse actualizarEstadoMisionActual(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento
    ) {
        return gestorMisionesService.actualizarEstadoMisionActual(new Documento(tipoDocumento, documento));
    }

    @GetMapping("/disponibles")
    public List<MisionDisponibleResponse> getMisionesDisponibles(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento
    ) {
        return gestorMisionesService.getMisionesDisponibles(new Documento(tipoDocumento, documento)).stream()
            .map(this::construirRespuestaMisionDisponible)
            .toList();
    }

    @GetMapping("/actual")
    public EstadoMisionActualResponse getEstadoMisionActual(
        @RequestParam TipoDocumento tipoDocumento,
        @RequestParam String documento
    ) {
        return gestorMisionesService.getEstadoMisionActual(new Documento(tipoDocumento, documento));
    }

    private MisionDisponibleResponse construirRespuestaMisionDisponible(Mision mision) {
        return new MisionDisponibleResponse(
            mision.getDescripcion(),
            mision.getInsignia().getTextoDescriptivo(),
            mision.objetivo()
        );
    }
}

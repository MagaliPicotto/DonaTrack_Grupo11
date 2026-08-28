package com.donatrack.incentivos.misiones.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.misiones.dto.MisionDisponibleResponse;
import com.donatrack.incentivos.misiones.service.GestorMisionesService;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;

@RestController
@RequestMapping("/perfiles-incentivos/{tipoDocumento}/{documento}")
public class MisionesController {

    private final GestorMisionesService gestorMisionesService;

    public MisionesController(GestorMisionesService gestorMisionesService) {
        this.gestorMisionesService = gestorMisionesService;
    }

    @PatchMapping("/mision-actual")
    public EstadoMisionActualResponse actualizarProgresoMisionActual(
        @PathVariable TipoDocumento tipoDocumento,
        @PathVariable String documento
    ) {
        return gestorMisionesService.actualizarProgresoMisionActual(new Documento(tipoDocumento, documento));
    }

    @GetMapping("/misiones-disponibles")
    public List<MisionDisponibleResponse> getMisionesDisponibles(
        @PathVariable TipoDocumento tipoDocumento,
        @PathVariable String documento
    ) {
        return gestorMisionesService.getMisionesDisponibles(new Documento(tipoDocumento, documento)).stream()
            .map(this::construirRespuestaMisionDisponible)
            .toList();
    }

    @GetMapping("/mision-actual")
    public EstadoMisionActualResponse getEstadoMisionActual(
        @PathVariable TipoDocumento tipoDocumento,
        @PathVariable String documento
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

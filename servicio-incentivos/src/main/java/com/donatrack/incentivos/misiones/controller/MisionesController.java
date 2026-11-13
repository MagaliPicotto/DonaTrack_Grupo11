package com.donatrack.incentivos.misiones.controller;

import com.donatrack.incentivos.autorizacion.anotaciones.Roles;
import com.donatrack.incentivos.autorizacion.dominio.Rol;
import com.donatrack.incentivos.autorizacion.service.VerificadorPropiedad;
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
    private final VerificadorPropiedad verificadorPropiedad;

    public MisionesController(GestorMisionesService gestorMisionesService,
            VerificadorPropiedad verificadorPropiedad) {
        this.verificadorPropiedad = verificadorPropiedad;
        this.gestorMisionesService = gestorMisionesService;
    }

    @Roles(Rol.SERVICIO)
    @PatchMapping("/mision-actual")
    public EstadoMisionActualResponse actualizarProgresoMisionActual(
        @PathVariable UUID idPersona
    ) {
        return gestorMisionesService.actualizarProgresoMisionActual(idPersona);
    }

    @Roles({ Rol.ADMIN, Rol.DONANTE })
    @GetMapping("/misiones-disponibles")
    public List<MisionDisponibleResponse> getMisionesDisponibles(
        @PathVariable UUID idPersona
    ) {
        verificadorPropiedad.exigirPersona(idPersona);
        return gestorMisionesService.getMisionesDisponibles(idPersona).stream()
            .map(this::construirRespuestaMisionDisponible)
            .toList();
    }

    @Roles({ Rol.ADMIN, Rol.DONANTE })
    @GetMapping("/mision-actual")
    public EstadoMisionActualResponse getEstadoMisionActual(
        @PathVariable UUID idPersona
    ) {
        verificadorPropiedad.exigirPersona(idPersona);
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

package com.donatrack.incentivos.misiones.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.incentivos.config.SoloAdminOServicio;
import com.donatrack.incentivos.misiones.service.GestorMisionesService;

@RestController
@RequestMapping("/misiones")
public class MisionesAdminController {

    private final GestorMisionesService gestorMisionesService;

    public MisionesAdminController(GestorMisionesService gestorMisionesService) {
        this.gestorMisionesService = gestorMisionesService;
    }

    @SoloAdminOServicio
    @PostMapping("/actualizar-progreso-periodico")
    public ResponseEntity<Void> actualizarProgresoMisionesPeriodico() {
        gestorMisionesService.actualizarProgresoMisionesPeriodico();
        return ResponseEntity.ok().build();
    }
}

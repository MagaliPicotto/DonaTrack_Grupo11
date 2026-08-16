package com.logistica.servicio_logistica.donacionAsignada.controllers;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.donacionAsignada.dto.DonacionAsignadaDto;
import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;

@RestController
@RequestMapping("/donaciones-asignadas")
public class DonacionAsignadaController {

    private final GestorDonaciones gestorDonaciones;

    public DonacionAsignadaController(GestorDonaciones gestorDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
    }

    @PostMapping
    public void agregarDonacion(@RequestBody DonacionAsignadaDto dto) {
        gestorDonaciones.agregarDonacion(dto);
    }

    @GetMapping
    public List<DonacionAsignadaDto> obtenerDonaciones() {
        return gestorDonaciones.obtenerDonaciones();
    }
}
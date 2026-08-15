package com.logistica.servicio_logistica.donacionAsignada.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.donacionAsignada.dto.DonacionAsignadaDto;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;

@Service
public class GestorDonaciones {

    public void agregarDonacion(DonacionAsignadaDto dto) {

        DonacionAsignada donacion = new DonacionAsignada(
                dto.volumen(),
                dto.altura(),
                dto.carga(),
                dto.direccionAsignada()
        );
    }

    public List<DonacionAsignadaDto> obtenerDonaciones() {
        // buscar con repository
        return null;
    }
}
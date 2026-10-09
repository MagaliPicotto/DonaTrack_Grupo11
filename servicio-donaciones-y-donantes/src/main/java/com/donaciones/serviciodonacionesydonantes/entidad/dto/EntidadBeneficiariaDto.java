package com.donaciones.serviciodonacionesydonantes.entidad.dto;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;

import io.swagger.v3.oas.annotations.media.Schema;

public record EntidadBeneficiariaDto(
    @Schema(example = "Comedor Los Amigos")
    String razonSocial,
    @Schema(example = "ONG")
    TipoJuridico tipoJuridico,
    @Schema(example = "Asistencia alimentaria")
    String rubro,

    List<ContactoDto> contactos,
    DireccionDto direccion,
    DocumentoDto documento
) {}

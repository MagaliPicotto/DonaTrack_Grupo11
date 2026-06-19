package com.donaciones.serviciodonacionesydonantes.dto.donanteDto;

import com.donaciones.serviciodonacionesydonantes.models.enums.TipoContacto;

public record ContactoDto(TipoContacto tipo, String detalle) {}

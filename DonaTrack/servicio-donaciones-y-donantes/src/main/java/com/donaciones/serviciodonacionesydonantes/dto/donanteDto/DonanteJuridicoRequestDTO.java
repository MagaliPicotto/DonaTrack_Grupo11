package com.donaciones.serviciodonacionesydonantes.dto.donanteDto;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.enums.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoJuridico;

public record DonanteJuridicoRequestDTO(
    TipoDocumento tipoDocumento,
    String documento,
    String razonSocial,
    TipoJuridico tipo,
    String rubro,
    List<ContactoDto> contactos,
    String emailContactoPredeterminado
) {}

package com.donaciones.serviciodonacionesydonantes.dto.donanteDto;

import java.time.LocalDate;
import java.util.List;
import com.donaciones.serviciodonacionesydonantes.models.enums.Genero;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoDocumento;

public record DonanteHumanoRequestDTO(
    TipoDocumento tipoDocumento,
    String documento,
    String nombre,
    String apellido,
    LocalDate fechaNacimiento,
    Genero genero,
    DireccionDto direccion,
    List<ContactoDto> contactos,
    String emailContactoPredeterminado  // usamos el email para identificar cuál es el predeterminado
) {}
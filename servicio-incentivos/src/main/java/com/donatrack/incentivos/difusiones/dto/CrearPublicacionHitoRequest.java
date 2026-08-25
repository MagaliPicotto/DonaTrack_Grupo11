package com.donatrack.incentivos.difusiones.dto;

import com.donatrack.incentivos.difusiones.dominio.RedSocial;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;

public record CrearPublicacionHitoRequest(
    TipoDocumento tipoDocumento,
    String documento,
    RedSocial redSocial
) {
}

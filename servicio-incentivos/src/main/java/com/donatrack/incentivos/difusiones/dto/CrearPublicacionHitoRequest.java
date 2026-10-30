package com.donatrack.incentivos.difusiones.dto;

import com.donatrack.incentivos.difusiones.dominio.RedSocial;
import java.util.UUID;

public record CrearPublicacionHitoRequest(
    UUID idPersona,
    RedSocial redSocial
) {
}

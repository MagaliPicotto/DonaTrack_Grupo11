package com.donatrack.incentivos.perfil.dto;

import java.util.List;
import java.util.UUID;

public record PerfilIncentivoResponse(
    UUID idPersona,
    String categoria,
    String misionActual,
    boolean insigniasVisibles,
    List<MisionAsignadaResponse> misionesCompletadas,
    List<String> insignias
) {
}


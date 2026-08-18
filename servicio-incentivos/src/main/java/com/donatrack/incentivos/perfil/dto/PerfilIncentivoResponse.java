package com.donatrack.incentivos.perfil.dto;

import java.util.List;

public record PerfilIncentivoResponse(
    String tipoDocumento,
    String documento,
    String categoria,
    String misionActual,
    boolean insigniasVisibles,
    List<MisionAsignadaResponse> misionesCompletadas,
    List<String> insignias
) {
}


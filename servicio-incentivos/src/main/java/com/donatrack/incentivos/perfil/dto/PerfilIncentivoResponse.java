package com.donatrack.incentivos.perfil.dto;

import java.util.List;

public record PerfilIncentivoResponse(
    Long idDonante,
    String categoria,
    String misionActual,
    boolean insigniasVisibles,
    List<MisionCompletadaResponse> misionesCompletadas,
    List<String> insignias
) {
}

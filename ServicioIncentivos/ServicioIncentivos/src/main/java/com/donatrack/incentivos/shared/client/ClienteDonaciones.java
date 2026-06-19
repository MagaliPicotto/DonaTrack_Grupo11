package com.donatrack.incentivos.shared.client;

import com.donatrack.incentivos.estadisticas.dominio.HistorialDonaciones;
import java.time.LocalDate;

public interface ClienteDonaciones {

    HistorialDonaciones obtenerDonacionesDonante(Long idDonante, LocalDate desde, LocalDate hasta);
}

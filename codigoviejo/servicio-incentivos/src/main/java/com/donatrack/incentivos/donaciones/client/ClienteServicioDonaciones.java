package com.donatrack.incentivos.donaciones.client;

import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import java.time.LocalDate;

public interface ClienteServicioDonaciones {

    HistorialDonaciones obtenerDonacionesDonante(Long idDonante, LocalDate desde, LocalDate hasta);

    ContactoDonante obtenerContactoPredeterminado(Long idDonante);
}

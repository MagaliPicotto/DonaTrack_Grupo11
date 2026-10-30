package com.donatrack.incentivos.donaciones.client;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import java.time.LocalDate;
import java.util.UUID;

public interface ClienteServicioDonaciones {

    HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta);

    default PersonaDonante obtenerPersona(UUID idPersona) {
        throw new UnsupportedOperationException("Obtener persona no implementado.");
    }
}

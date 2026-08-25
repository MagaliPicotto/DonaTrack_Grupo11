package com.donatrack.incentivos.donaciones.client;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.perfil.dominio.Documento;
import java.time.LocalDate;

public interface ClienteServicioDonaciones {

    HistorialDonaciones obtenerDonacionesPersona(Documento documento, LocalDate desde, LocalDate hasta);

    default PersonaDonante obtenerPersona(Documento documento) {
        throw new UnsupportedOperationException("Obtener persona no implementado.");
    }
}

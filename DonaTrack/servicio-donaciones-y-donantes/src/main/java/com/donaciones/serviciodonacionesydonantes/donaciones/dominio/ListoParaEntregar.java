package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class ListoParaEntregar extends EstadoDonacion {
    public ListoParaEntregar(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}

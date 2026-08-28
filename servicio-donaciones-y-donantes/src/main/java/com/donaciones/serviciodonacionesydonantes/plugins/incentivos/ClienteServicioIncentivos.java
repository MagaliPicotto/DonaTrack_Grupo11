package com.donaciones.serviciodonacionesydonantes.plugins.incentivos;

import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

public interface ClienteServicioIncentivos {

    void crearPerfilIncentivo(TipoDocumento tipoDocumento, String documento);

    void actualizarProgresoMision(TipoDocumento tipoDocumento, String documento);
}

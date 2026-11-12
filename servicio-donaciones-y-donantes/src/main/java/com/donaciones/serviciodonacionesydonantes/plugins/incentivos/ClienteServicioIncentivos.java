package com.donaciones.serviciodonacionesydonantes.plugins.incentivos;

import java.util.UUID;

public interface ClienteServicioIncentivos {

    void crearPerfilIncentivo(UUID idPersona);

    void actualizarProgresoMision(UUID idPersona);

    void darDeBajaPerfil(UUID idPersona);
}

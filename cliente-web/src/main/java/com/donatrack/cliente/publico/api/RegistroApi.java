package com.donatrack.cliente.publico.api;

import com.donatrack.cliente.publico.formularios.RegistroEntidadForm;
import com.donatrack.cliente.publico.formularios.RegistroHumanoForm;
import com.donatrack.cliente.publico.formularios.RegistroJuridicoForm;

/** Alta pública de cuentas. */
public interface RegistroApi {

    /** donaciones: POST /donantes (tipoPersona=HUMANA) */
    void registrarDonanteHumano(RegistroHumanoForm form);

    /** donaciones: POST /donantes (tipoPersona=JURIDICA) */
    void registrarDonanteJuridico(RegistroJuridicoForm form);

    /** donaciones: POST /entidades (queda pendiente hasta que una persona administradora la valide). */
    void registrarEntidad(RegistroEntidadForm form);

}

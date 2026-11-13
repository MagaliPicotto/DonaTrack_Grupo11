package com.donatrack.cliente.publico.api.mock;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.donatrack.cliente.publico.api.RegistroApi;
import com.donatrack.cliente.publico.formularios.RegistroEntidadForm;
import com.donatrack.cliente.publico.formularios.RegistroHumanoForm;
import com.donatrack.cliente.publico.formularios.RegistroJuridicoForm;

/** Mock de RegistroApi: no guarda nada (regla del equipo: solo datos mock). */
@Component
@Profile("!api")
public class RegistroApiMock implements RegistroApi {

    @Override
    public void registrarDonanteHumano(RegistroHumanoForm form) {
        // Sin persistencia: la versión REST hará POST /donantes con tipoPersona=HUMANA.
    }

    @Override
    public void registrarDonanteJuridico(RegistroJuridicoForm form) {
        // Sin persistencia: la versión REST hará POST /donantes con tipoPersona=JURIDICA.
    }

    @Override
    public void registrarEntidad(RegistroEntidadForm form) {
        // Sin persistencia: la versión REST hará POST /entidades.
    }

}

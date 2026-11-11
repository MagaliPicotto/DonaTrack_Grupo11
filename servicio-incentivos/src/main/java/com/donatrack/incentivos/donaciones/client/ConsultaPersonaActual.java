package com.donatrack.incentivos.donaciones.client;

import java.util.UUID;

/** Pregunta a donaciones qué donante corresponde al token de quien hizo el pedido. */
public interface ConsultaPersonaActual {

    /** Id del donante vinculado a ese access token, o vacío si no tiene. */
    UUID idDonanteDelToken(String token);
}

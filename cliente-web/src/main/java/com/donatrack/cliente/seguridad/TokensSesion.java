package com.donatrack.cliente.seguridad;

import java.io.Serializable;
import java.time.Instant;

/** Tokens del usuario guardados en la sesión del servidor del front. Nunca se mandan al navegador. */
public record TokensSesion(String accessToken, String refreshToken, Instant venceAccess, Instant venceRefresh)
        implements Serializable {

    /** Se renueva un poco antes de que venza, para no mandar un token que expire en el camino. */
    private static final long MARGEN_SEGUNDOS = 30;

    public static TokensSesion de(SesionAutenticacion sesion) {
        Instant ahora = Instant.now();
        return new TokensSesion(sesion.accessToken(), sesion.refreshToken(),
            ahora.plusSeconds(sesion.expiraEn()), ahora.plusSeconds(sesion.refreshExpiraEn()));
    }

    public boolean accessPorVencer() {
        return Instant.now().isAfter(venceAccess.minusSeconds(MARGEN_SEGUNDOS));
    }
}

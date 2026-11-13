package com.donatrack.cliente.seguridad;

import org.springframework.stereotype.Component;

/** Devuelve un access token vigente del usuario, renovándolo con el refresh token si está por vencer. */
@Component
public class RenovadorTokens {

    private final ClienteAutenticacion autenticacion;

    public RenovadorTokens(ClienteAutenticacion autenticacion) {
        this.autenticacion = autenticacion;
    }

    public String tokenVigente(UsuarioWeb usuario) {
        TokensSesion tokens = usuario.getTokens();
        if (!tokens.accessPorVencer()) {
            return tokens.accessToken();
        }
        synchronized (usuario) {
            tokens = usuario.getTokens();
            if (tokens.accessPorVencer()) {
                try {
                    tokens = TokensSesion.de(autenticacion.refrescar(tokens.refreshToken()));
                } catch (ErrorServicioException e) {
                    if (e.esNoAutorizado()) {
                        throw new SesionVencidaException("Tu sesión venció. Iniciá sesión de nuevo.");
                    }
                    throw e;
                }
                usuario.actualizarTokens(tokens);
            }
            return tokens.accessToken();
        }
    }
}

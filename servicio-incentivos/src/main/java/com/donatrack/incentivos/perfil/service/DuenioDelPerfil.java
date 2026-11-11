package com.donatrack.incentivos.perfil.service;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import com.donatrack.incentivos.donaciones.client.ConsultaPersonaActual;

/**
 * El id del perfil es el id del donante. Quién es el donante del token lo dice donaciones,
 * no el rol del JWT.
 */
@Service
public class DuenioDelPerfil {

    private final ConsultaPersonaActual consultaPersonaActual;

    public DuenioDelPerfil(ConsultaPersonaActual consultaPersonaActual) {
        this.consultaPersonaActual = consultaPersonaActual;
    }

    public boolean esElDonante(Authentication autenticacion, UUID idPersona) {
        if (idPersona == null || autenticacion == null || !(autenticacion.getPrincipal() instanceof Jwt jwt)) {
            return false;
        }
        try {
            return idPersona.equals(consultaPersonaActual.idDonanteDelToken(jwt.getTokenValue()));
        } catch (RuntimeException e) {
            return false;
        }
    }
}

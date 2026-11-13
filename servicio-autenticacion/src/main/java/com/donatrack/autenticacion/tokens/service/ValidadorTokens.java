package com.donatrack.autenticacion.tokens.service;

import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.keycloak.client.KeycloakOidc;
import com.donatrack.autenticacion.keycloak.client.dto.Introspeccion;
import com.donatrack.autenticacion.tokens.dto.ResultadoValidacion;
import com.donatrack.autenticacion.usuario.dominio.Rol;

/**
 * Valida tokens de usuario con la introspección de Keycloak: además de firma y vencimiento, detecta sesiones cerradas
 * (logout) y usuarios deshabilitados en el momento. No se cachea: cada pedido se valida en vivo.
 */
@Service
public class ValidadorTokens {

    private final KeycloakOidc keycloak;

    public ValidadorTokens(KeycloakOidc keycloak) {
        this.keycloak = keycloak;
    }

    public ResultadoValidacion validar(String token) {
        if (token == null || token.isBlank()) {
            return ResultadoValidacion.inactivo();
        }
        Introspeccion introspeccion = keycloak.introspeccionar(token);
        if (!introspeccion.activo()) {
            return ResultadoValidacion.inactivo();
        }
        String rol = Rol.entre(introspeccion.roles()).map(Enum::name).orElse(null);
        return new ResultadoValidacion(true, introspeccion.idUsuario(), introspeccion.email(), rol);
    }
}

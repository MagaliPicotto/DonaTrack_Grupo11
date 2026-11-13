package com.donatrack.autenticacion.keycloak.client;

import com.donatrack.autenticacion.keycloak.client.dto.Introspeccion;
import com.donatrack.autenticacion.keycloak.client.dto.TokensKeycloak;

/**
 * Endpoints OpenID Connect de Keycloak, usados con el cliente {@code donatrack-app}. Es el único lugar del sistema
 * que pide, renueva, revoca o valida tokens de usuario contra Keycloak.
 */
public interface KeycloakOidc {

    /** Login con email y contraseña. CredencialesInvalidasException si son incorrectas o el usuario está deshabilitado. */
    TokensKeycloak login(String email, String contrasena);

    /** Nuevos tokens a partir del refresh token. CredencialesInvalidasException si venció o la sesión fue cerrada. */
    TokensKeycloak refrescar(String refreshToken);

    /** Cierra la sesión de Keycloak a la que pertenece el refresh token: sus tokens dejan de estar activos. */
    void logout(String refreshToken);

    /** Pregunta a Keycloak si el access token sigue activo (firma, vencimiento, sesión abierta, usuario habilitado). */
    Introspeccion introspeccionar(String accessToken);
}

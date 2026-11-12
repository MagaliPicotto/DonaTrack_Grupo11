package com.donatrack.autenticacion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Dónde está Keycloak y con qué clientes se habla con él (ver application.properties):
 * <ul>
 *   <li>{@code clientId}/{@code clientSecret}: service account que administra los usuarios del realm.</li>
 *   <li>{@code loginClientId}/{@code loginClientSecret}: cliente {@code donatrack-app}, con el que se hace login,
 *       refresh, logout e introspección de tokens.</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "app.keycloak")
public record KeycloakProperties(
    String url,
    String realm,
    String clientId,
    String clientSecret,
    String loginClientId,
    String loginClientSecret
) {
}

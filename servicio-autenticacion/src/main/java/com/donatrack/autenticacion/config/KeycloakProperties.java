package com.donatrack.autenticacion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Dónde está Keycloak y con qué cliente se administra el realm (ver application.properties). */
@ConfigurationProperties(prefix = "app.keycloak")
public record KeycloakProperties(String url, String realm, String clientId, String clientSecret) {
}

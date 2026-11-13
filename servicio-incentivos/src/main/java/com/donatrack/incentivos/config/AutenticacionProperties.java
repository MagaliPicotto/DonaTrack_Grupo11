package com.donatrack.incentivos.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** URL del servicio de autenticación y token interno compartido por los servicios. */
@ConfigurationProperties(prefix = "app.autenticacion")
public record AutenticacionProperties(String url, String tokenInterno) {
}

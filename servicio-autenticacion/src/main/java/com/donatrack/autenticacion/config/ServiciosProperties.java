package com.donatrack.autenticacion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Token interno compartido por los servicios y URL del servicio de donaciones. */
@ConfigurationProperties(prefix = "app.servicios")
public record ServiciosProperties(String tokenInterno, String donacionesUrl) {
}

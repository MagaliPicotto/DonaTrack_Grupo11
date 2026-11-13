package com.broker.broker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Servicio de autenticación (autoriza los pedidos) y token interno compartido por los servicios. */
@ConfigurationProperties(prefix = "app.autenticacion")
public record AutenticacionProperties(String url, String tokenInterno) {
}

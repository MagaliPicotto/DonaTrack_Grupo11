package com.donaciones.serviciodonacionesydonantes.plugins.autenticacion;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** URL del servicio de autenticación y token interno compartido por los servicios. */
@ConfigurationProperties(prefix = "app.autenticacion")
public record AutenticacionProperties(String url, String tokenInterno) {
}

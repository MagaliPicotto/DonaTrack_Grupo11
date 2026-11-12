package com.donatrack.incentivos.seguridad;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Servicio de autenticación (valida tokens de usuario) y token interno compartido por los servicios. */
@ConfigurationProperties(prefix = "app.autenticacion")
public record SeguridadProperties(String url, String tokenInterno) {
}

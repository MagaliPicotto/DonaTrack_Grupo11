package com.donatrack.autenticacion.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * "Olvidé mi contraseña": página del front donde se elige la contraseña nueva (el mail lleva un link a ella con el
 * token) y cuánto dura el link.
 */
@ConfigurationProperties(prefix = "app.recuperacion")
public record RecuperacionProperties(String urlRestablecer, Duration vigencia) {
}

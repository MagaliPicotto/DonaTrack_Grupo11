package com.donatrack.incentivos.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.access.prepost.PreAuthorize;

/**
 * El perfil es el del donante logueado (donaciones lo confirma con el token del pedido),
 * o quien llama es un admin o un servicio.
 * El parámetro del id tiene que llamarse {@code idPersona}.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasAnyRole('ADMIN', 'SERVICIO') or @duenioDelPerfil.esElDonante(authentication, #idPersona)")
public @interface DelPerfil {
}

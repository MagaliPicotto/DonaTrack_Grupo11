package com.donaciones.serviciodonacionesydonantes.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.access.prepost.PreAuthorize;

/**
 * La necesidad es de la entidad del usuario logueado, o quien llama es un admin o un servicio.
 * El parámetro del id tiene que llamarse {@code id}.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasAnyRole('ADMIN', 'SERVICIO') or @personaActualService.esLaEntidadDeLaNecesidad(authentication, #id)")
public @interface DeLaNecesidad {
}

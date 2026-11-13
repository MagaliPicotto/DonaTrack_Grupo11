package com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Roles que pueden usar el endpoint (alcanza con tener uno). Puesta en la clase, aplica a todos sus métodos que no
 * declaren la suya. Todo endpoint debe tener {@code @Roles} o {@link Publico}; si no tiene ninguna, se rechaza.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.METHOD, ElementType.TYPE })
public @interface Roles {

    Rol[] value();
}

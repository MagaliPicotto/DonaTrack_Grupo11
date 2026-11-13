package com.donaciones.serviciodonacionesydonantes.autorizacion.anotaciones;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Endpoint que se puede usar sin iniciar sesión. Si el pedido igual trae un token, se valida para saber quién es
 * (por ejemplo, el listado de donaciones muestra más cosas a un admin).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ ElementType.METHOD, ElementType.TYPE })
public @interface Publico {
}

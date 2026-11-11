package com.donaciones.serviciodonacionesydonantes.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.access.prepost.PreAuthorize;

/** Endpoints que disparan procesos internos (jobs periódicos, importaciones): solo un ADMIN u otro servicio. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasAnyRole('ADMIN', 'SERVICIO')")
public @interface SoloAdminOServicio {
}

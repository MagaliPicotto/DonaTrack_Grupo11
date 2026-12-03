package com.broker.broker.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.broker.broker.autorizacion.interceptor.InterceptorAutorizacion;

/** Registra el interceptor de autorización: corre antes de cada endpoint. */
@Configuration
public class InterceptoresConfig implements WebMvcConfigurer {

    private final InterceptorAutorizacion interceptorAutorizacion;

    public InterceptoresConfig(InterceptorAutorizacion interceptorAutorizacion) {
        this.interceptorAutorizacion = interceptorAutorizacion;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        // La página de error no es un controller nuestro: no lleva @Roles ni @Publico.
        registro.addInterceptor(interceptorAutorizacion).excludePathPatterns("/error", "/actuator/**");
    }
}

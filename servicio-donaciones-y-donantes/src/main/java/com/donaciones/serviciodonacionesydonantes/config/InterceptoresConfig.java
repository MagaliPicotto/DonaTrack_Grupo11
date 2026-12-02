package com.donaciones.serviciodonacionesydonantes.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.donaciones.serviciodonacionesydonantes.autorizacion.interceptor.InterceptorAutorizacion;

/** Registra el interceptor de autorización: corre antes de cada endpoint. */
@Configuration
public class InterceptoresConfig implements WebMvcConfigurer {

    private final InterceptorAutorizacion interceptorAutorizacion;

    public InterceptoresConfig(InterceptorAutorizacion interceptorAutorizacion) {
        this.interceptorAutorizacion = interceptorAutorizacion;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        // Swagger y la página de error no son controllers nuestros: no llevan @Roles ni @Publico.
        registro.addInterceptor(interceptorAutorizacion)
            .excludePathPatterns("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error", "/actuator/**");
    }
}

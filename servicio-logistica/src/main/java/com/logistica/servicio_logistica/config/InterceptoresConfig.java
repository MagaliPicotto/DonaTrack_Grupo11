package com.logistica.servicio_logistica.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.logistica.servicio_logistica.autorizacion.InterceptorTokenInterno;

/** Registra el interceptor del token interno: corre antes de cada endpoint. */
@Configuration
public class InterceptoresConfig implements WebMvcConfigurer {

    private final InterceptorTokenInterno interceptorTokenInterno;

    public InterceptoresConfig(InterceptorTokenInterno interceptorTokenInterno) {
        this.interceptorTokenInterno = interceptorTokenInterno;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        // Swagger y la página de error quedan abiertos, como antes.
        registro.addInterceptor(interceptorTokenInterno)
            .excludePathPatterns("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error", "/actuator/**");
    }
}

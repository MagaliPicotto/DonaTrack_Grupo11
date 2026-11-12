package com.donatrack.autenticacion.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import com.donatrack.autenticacion.config.ServiciosProperties;
import com.donatrack.autenticacion.tokens.service.ValidadorTokens;

/**
 * Seguridad del servicio: sin sesión (cada pedido trae su token) y sin CSRF (no hay cookies). Acá solo se declaran
 * los endpoints públicos; los permisos de cada endpoint están en su controller con {@code @PreAuthorize}.
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, ServiciosProperties servicios,
            ValidadorTokens validadorTokens) throws Exception {
        PathPatternRequestMatcher.Builder ruta = PathPatternRequestMatcher.withDefaults();
        FiltroAutenticacion filtro = new FiltroAutenticacion(servicios.tokenInterno(), validadorTokens::validar);

        return http
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(filtro, AnonymousAuthenticationFilter.class)
            .exceptionHandling(errores -> errores
                .authenticationEntryPoint(RespuestasSeguridad.noAutenticado())
                .accessDeniedHandler(RespuestasSeguridad.accesoDenegado()))
            .authorizeHttpRequests(permisos -> permisos
                .requestMatchers(
                    ruta.matcher(HttpMethod.POST, "/api/login"),
                    ruta.matcher(HttpMethod.POST, "/api/refresh"),
                    ruta.matcher(HttpMethod.POST, "/api/registro"),
                    ruta.matcher(HttpMethod.POST, "/api/contrasena/recuperacion"),
                    ruta.matcher("/api/swagger-ui/**"),
                    ruta.matcher("/api/swagger-ui.html"),
                    ruta.matcher("/api/v3/api-docs/**"),
                    ruta.matcher("/error")).permitAll()
                .anyRequest().authenticated())
            .build();
    }
}

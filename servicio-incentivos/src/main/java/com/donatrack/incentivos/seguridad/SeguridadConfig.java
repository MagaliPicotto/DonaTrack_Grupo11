package com.donatrack.incentivos.seguridad;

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

/**
 * Seguridad del servicio: sin sesión y sin CSRF. Acá solo se declaran los endpoints públicos; los permisos de cada
 * endpoint están en su controller con {@code @PreAuthorize}.
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, SeguridadProperties propiedades,
            ClienteAutenticacion clienteAutenticacion) throws Exception {
        PathPatternRequestMatcher.Builder ruta = PathPatternRequestMatcher.withDefaults();
        FiltroAutenticacion filtro = new FiltroAutenticacion(propiedades.tokenInterno(), clienteAutenticacion);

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
                    // Ranking mensual (top 3 visible en la aplicación) y KPIs de la landing.
                    ruta.matcher(HttpMethod.GET, "/api/ranking"),
                    ruta.matcher(HttpMethod.GET, "/api/estadisticas/sistema"),
                    // Instagram descarga la imagen generada desde acá.
                    ruta.matcher(HttpMethod.GET, "/api/difusiones/imagenes/**"),
                    // Callbacks de n8n: su seguridad queda pendiente (ver justificaciones de diseño).
                    ruta.matcher(HttpMethod.POST, "/api/difusiones/{idPublicacion}/imagen"),
                    ruta.matcher(HttpMethod.POST, "/api/difusiones/callback-publicacion"),
                    ruta.matcher("/api/swagger-ui/**"),
                    ruta.matcher("/api/swagger-ui.html"),
                    ruta.matcher("/api/v3/api-docs/**"),
                    ruta.matcher("/error")).permitAll()
                .anyRequest().authenticated())
            .build();
    }
}

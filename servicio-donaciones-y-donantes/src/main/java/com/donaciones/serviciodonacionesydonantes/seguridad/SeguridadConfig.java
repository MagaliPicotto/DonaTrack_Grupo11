package com.donaciones.serviciodonacionesydonantes.seguridad;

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

import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.AutenticacionProperties;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

/**
 * Seguridad del servicio: sin sesión (cada pedido trae su token) y sin CSRF (no hay cookies). Acá solo se declaran
 * los endpoints públicos (landing, mapa, catálogo de entidades y necesidades); los permisos de cada endpoint están
 * en su controller con {@code @PreAuthorize}.
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http, AutenticacionProperties propiedades,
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
                    ruta.matcher(HttpMethod.GET, "/api/categorias/**"),
                    ruta.matcher(HttpMethod.GET, "/api/fotos/**"),
                    ruta.matcher(HttpMethod.GET, "/api/entidades"),
                    ruta.matcher(HttpMethod.GET, "/api/entidades/{id}"),
                    ruta.matcher(HttpMethod.GET, "/api/entidades/{id}/necesidades"),
                    ruta.matcher(HttpMethod.GET, "/api/necesidades/**"),
                    // Landing y mapa: sin login solo se ven las donaciones entregadas (lo fuerza el controller).
                    ruta.matcher(HttpMethod.GET, "/api/donaciones-independientes"),
                    ruta.matcher("/api/swagger-ui/**"),
                    ruta.matcher("/api/swagger-ui.html"),
                    ruta.matcher("/api/v3/api-docs/**"),
                    ruta.matcher("/error")).permitAll()
                .anyRequest().authenticated())
            .build();
    }
}

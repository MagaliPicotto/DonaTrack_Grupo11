package com.logistica.servicio_logistica.seguridad;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import jakarta.servlet.http.HttpServletResponse;

/** Todo /api/** exige el token interno (rol SERVICIO). Swagger queda público: es solo documentación. */
@Configuration
public class SeguridadConfig {

    @Bean
    public SecurityFilterChain cadenaSeguridad(HttpSecurity http,
            @Value("${app.seguridad.token-interno}") String tokenInterno) throws Exception {
        PathPatternRequestMatcher.Builder ruta = PathPatternRequestMatcher.withDefaults();
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(new FiltroTokenInterno(tokenInterno), AnonymousAuthenticationFilter.class)
            .exceptionHandling(errores -> errores
                .authenticationEntryPoint((pedido, respuesta, e) -> error(respuesta, HttpStatus.UNAUTHORIZED,
                    "Se requiere el token interno (Authorization: Bearer <token>)."))
                .accessDeniedHandler((pedido, respuesta, e) -> error(respuesta, HttpStatus.FORBIDDEN,
                    "Solo otros servicios de DonaTrack pueden llamar a logística.")))
            .authorizeHttpRequests(permisos -> permisos
                .requestMatchers(
                    ruta.matcher("/api/swagger-ui/**"),
                    ruta.matcher("/api/swagger-ui.html"),
                    ruta.matcher("/api/v3/api-docs/**"),
                    ruta.matcher("/error")).permitAll()
                .anyRequest().hasRole("SERVICIO"))
            .build();
    }

    private static void error(HttpServletResponse respuesta, HttpStatus estado, String detalle) throws IOException {
        respuesta.setStatus(estado.value());
        respuesta.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        respuesta.setCharacterEncoding("UTF-8");
        respuesta.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + estado.getReasonPhrase()
            + "\",\"status\":" + estado.value() + ",\"detail\":\"" + detalle + "\"}");
    }
}

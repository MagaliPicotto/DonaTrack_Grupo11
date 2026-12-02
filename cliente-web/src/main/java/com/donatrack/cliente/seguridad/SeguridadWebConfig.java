package com.donatrack.cliente.seguridad;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import com.donatrack.cliente.web.PanelesPorRol;

/**
 * Seguridad del front: sesión en el servidor (cookie JSESSIONID) con formulario de login propio. El usuario se valida
 * contra servicio-autenticacion y sus tokens quedan en la sesión; nunca llegan al navegador. CSRF habilitado en todos
 * los formularios.
 */
@Configuration
public class SeguridadWebConfig {

    private static final Logger log = LoggerFactory.getLogger(SeguridadWebConfig.class);

    @Bean
    public SecurityFilterChain cadenaSeguridadWeb(HttpSecurity http, ProveedorAutenticacionDonaTrack proveedor,
            ClienteAutenticacion autenticacion) throws Exception {
        PathPatternRequestMatcher.Builder ruta = PathPatternRequestMatcher.withDefaults();
        return http
            .authenticationProvider(proveedor)
            .authorizeHttpRequests(permisos -> permisos
                // Completar el registro: solo quien entró con Google y todavía no tiene rol (va antes de /registro/**).
                .requestMatchers(ruta.matcher("/registro/completar/**")).hasRole("REGISTRO_PENDIENTE")
                .requestMatchers(
                    ruta.matcher("/"),
                    ruta.matcher("/login"),
                    ruta.matcher("/login/google/**"),
                    ruta.matcher("/registro/**"),
                    ruta.matcher("/recuperar-contrasena"),
                    ruta.matcher("/restablecer-contrasena"),
                    ruta.matcher("/sesion-expirada"),
                    ruta.matcher("/entidades/**"),
                    ruta.matcher("/mapa/**"),
                    ruta.matcher("/galeria/**"),
                    ruta.matcher("/ranking/**"),
                    ruta.matcher("/legal/**"),
                    ruta.matcher("/componentes/**"),
                    ruta.matcher("/css/**"),
                    ruta.matcher("/js/**"),
                    ruta.matcher("/img/**"),
                    ruta.matcher("/vendor/**"),
                    ruta.matcher("/.well-known/**"),
                    ruta.matcher("/favicon.ico"),
                    ruta.matcher("/actuator/health/**"),   // healthcheck de Docker (entrega 7)
                    ruta.matcher("/error")).permitAll()
                .requestMatchers(ruta.matcher("/donante/**")).hasRole("DONANTE")
                .requestMatchers(ruta.matcher("/entidad/**")).hasRole("ENTIDAD_BENEFICIARIA")
                .requestMatchers(ruta.matcher("/admin/**")).hasRole("ADMIN")
                .requestMatchers(ruta.matcher("/chofer/**")).hasRole("CHOFER")
                .anyRequest().authenticated())
            // Logueado pero con otro rol (por ejemplo un donante en /admin): la página "Sin permiso" con HTTP 403.
            .exceptionHandling(errores -> errores.accessDeniedPage("/sin-permiso"))
            .formLogin(login -> login
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("email")
                .passwordParameter("contrasena")
                .successHandler(alIngresar())
                .failureHandler((pedido, respuesta, error) -> respuesta.sendRedirect(pedido.getContextPath()
                    + (error instanceof AuthenticationServiceException ? "/login?caido" : "/login?error"))))
            .logout(salida -> salida
                .logoutUrl("/logout")
                .addLogoutHandler(cerrarSesionEnAutenticacion(autenticacion))
                .logoutSuccessUrl("/?salio"))
            .addFilterAfter(new FiltroCambioContrasena(), SecurityContextHolderFilter.class)
            .addFilterAfter(new FiltroRegistroPendiente(), FiltroCambioContrasena.class)
            .build();
    }

    /** Si tiene contraseña temporal va a cambiarla; si no, a la página que quería ver (o al panel de su rol). */
    private static SavedRequestAwareAuthenticationSuccessHandler alIngresar() {
        SavedRequestAwareAuthenticationSuccessHandler manejador = new SavedRequestAwareAuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(jakarta.servlet.http.HttpServletRequest pedido,
                    jakarta.servlet.http.HttpServletResponse respuesta,
                    org.springframework.security.core.Authentication autenticacion)
                    throws java.io.IOException, jakarta.servlet.ServletException {
                if (autenticacion.getPrincipal() instanceof UsuarioWeb usuario && usuario.isDebeCambiarContrasena()) {
                    respuesta.sendRedirect(pedido.getContextPath() + FiltroCambioContrasena.PAGINA_CAMBIO);
                    return;
                }
                super.onAuthenticationSuccess(pedido, respuesta, autenticacion);
            }

            @Override
            protected String determineTargetUrl(jakarta.servlet.http.HttpServletRequest pedido,
                    jakarta.servlet.http.HttpServletResponse respuesta,
                    org.springframework.security.core.Authentication autenticacion) {
                if (autenticacion.getPrincipal() instanceof UsuarioWeb usuario) {
                    return PanelesPorRol.inicio(usuario.getRol());
                }
                return super.determineTargetUrl(pedido, respuesta, autenticacion);
            }
        };
        manejador.setDefaultTargetUrl("/");
        return manejador;
    }

    /** Revoca la sesión en Keycloak (vía autenticación): el token deja de servir en todos los servicios. */
    private static LogoutHandler cerrarSesionEnAutenticacion(ClienteAutenticacion autenticacion) {
        return (pedido, respuesta, autenticacionActual) -> {
            if (autenticacionActual != null && autenticacionActual.getPrincipal() instanceof UsuarioWeb usuario) {
                try {
                    autenticacion.logout(usuario.getTokens());
                    log.info("Logout: usuario {} con rol {}", usuario.getIdUsuario(), usuario.getRol());
                } catch (RuntimeException e) {
                    // La sesión del front se cierra igual; el token vence solo en pocos minutos.
                    log.warn("Logout del usuario {}: no se pudo revocar la sesión en autenticación ({})",
                        usuario.getIdUsuario(), e.getClass().getSimpleName());
                }
            }
        };
    }
}

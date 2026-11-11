package com.donatrack.incentivos.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Este servicio solo atiende pedidos con un access token de Keycloak válido (firma, issuer y audiencia
 * {@code donatrack-api}, ver spring.security.oauth2.resourceserver.*). Los roles del realm quedan como
 * authorities {@code ROLE_*} para usar {@code @PreAuthorize("hasRole('ADMIN')")}.
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    public static final String REGISTRO_KEYCLOAK = "keycloak";

    private static final PathPatternRequestMatcher.Builder RUTA = PathPatternRequestMatcher.withDefaults();

    /**
     * Rutas completas (incluyen el servlet path /api). Además de Swagger quedan abiertas las que usan
     * terceros sin token: n8n (sube la imagen y avisa el resultado) e Instagram (baja la imagen).
     */
    static final RequestMatcher RUTAS_PUBLICAS = new OrRequestMatcher(Stream.of(
        RUTA.matcher("/api/swagger-ui.html"),
        RUTA.matcher("/api/swagger-ui/**"),
        RUTA.matcher("/api/v3/api-docs/**"),
        RUTA.matcher("/api/error"),
        RUTA.matcher(HttpMethod.GET, "/api/difusiones/imagenes/**"),
        RUTA.matcher(HttpMethod.POST, "/api/difusiones/*/imagen"),
        RUTA.matcher(HttpMethod.POST, "/api/difusiones/callback-publicacion")
    ).map(RequestMatcher.class::cast).toList());

    private static final Authentication ESTE_SERVICIO = new AnonymousAuthenticationToken(
        "servicio", "servicio-incentivos", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(RUTAS_PUBLICAS).permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(rolesDeKeycloak())))
            .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.disable());
        return http.build();
    }

    /**
     * Agrega el token propio de este servicio (client credentials) a las llamadas a donaciones.
     * No depende de quién hizo el pedido original, así que sirve también para los jobs.
     */
    @Bean
    OAuth2ClientHttpRequestInterceptor tokenDeServicio(ClientRegistrationRepository registros) {
        InMemoryOAuth2AuthorizedClientService tokens = new InMemoryOAuth2AuthorizedClientService(registros);
        AuthorizedClientServiceOAuth2AuthorizedClientManager manager =
            new AuthorizedClientServiceOAuth2AuthorizedClientManager(registros, tokens);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());

        OAuth2ClientHttpRequestInterceptor interceptor = new OAuth2ClientHttpRequestInterceptor(manager);
        interceptor.setClientRegistrationIdResolver(request -> REGISTRO_KEYCLOAK);
        interceptor.setPrincipalResolver(request -> ESTE_SERVICIO);
        interceptor.setAuthorizationFailureHandler(OAuth2ClientHttpRequestInterceptor.authorizationFailureHandler(tokens));
        return interceptor;
    }

    private static JwtAuthenticationConverter rolesDeKeycloak() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SeguridadConfig::rolesDelRealm);
        return converter;
    }

    /** Keycloak manda los roles del realm en {@code realm_access.roles}. */
    static Collection<GrantedAuthority> rolesDelRealm(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
            .map(rol -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + rol))
            .toList();
    }
}

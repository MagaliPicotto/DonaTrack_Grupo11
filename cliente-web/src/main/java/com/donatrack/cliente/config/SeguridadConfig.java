package com.donatrack.cliente.config;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Login contra Keycloak (OIDC, authorization code). El token queda en la sesión de este servidor y nunca
 * llega al navegador; {@link DonacionesClientConfig} lo agrega a cada llamada a las APIs.
 */
@Configuration
public class SeguridadConfig {

    public static final String REGISTRO_KEYCLOAK = "keycloak";
    public static final String URL_LOGIN = OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI
            + "/" + REGISTRO_KEYCLOAK;

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, ClientRegistrationRepository registros) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
                .requestMatchers("/", "/componentes/**", "/error").permitAll()
                .anyRequest().authenticated())
            .oauth2Login(login -> login
                .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(new ResolverConRegistro(registros))))
            .logout(logout -> logout.logoutSuccessHandler(cierreDeSesionEnKeycloak(registros)));
        return http.build();
    }

    /**
     * Se arma a mano en vez de con {@code issuer-uri}: dentro de Docker este servidor no alcanza la URL
     * pública de Keycloak, así que el navegador va a la pública y los pedidos de token a la interna.
     */
    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${keycloak.url-publica}") String urlPublica,
            @Value("${keycloak.url-interna}") String urlInterna,
            @Value("${keycloak.realm}") String realm,
            @Value("${keycloak.client-id}") String clientId,
            @Value("${keycloak.client-secret}") String clientSecret) {
        String issuer = urlPublica + "/realms/" + realm;
        String oidcPublico = issuer + "/protocol/openid-connect";
        String oidcInterno = urlInterna + "/realms/" + realm + "/protocol/openid-connect";

        ClientRegistration keycloak = ClientRegistration.withRegistrationId(REGISTRO_KEYCLOAK)
            .clientName("Keycloak")
            .clientId(clientId)
            .clientSecret(clientSecret)
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
            .scope("openid", "profile", "email")
            .issuerUri(issuer)
            .authorizationUri(oidcPublico + "/auth")
            .tokenUri(oidcInterno + "/token")
            .jwkSetUri(oidcInterno + "/certs")
            .userNameAttributeName("preferred_username")
            .providerConfigurationMetadata(Map.of("end_session_endpoint", oidcPublico + "/logout"))
            .build();
        return new InMemoryClientRegistrationRepository(keycloak);
    }

    /** Cierra también la sesión de Keycloak; si no, el próximo "Iniciar sesión" entra sin pedir la clave. */
    private static LogoutSuccessHandler cierreDeSesionEnKeycloak(ClientRegistrationRepository registros) {
        OidcClientInitiatedLogoutSuccessHandler handler = new OidcClientInitiatedLogoutSuccessHandler(registros);
        handler.setPostLogoutRedirectUri("{baseUrl}/");
        return handler;
    }

    /** Con {@code ?registro} en la URL de login, Keycloak muestra el formulario de alta en vez del de ingreso. */
    private static final class ResolverConRegistro implements OAuth2AuthorizationRequestResolver {

        private final OAuth2AuthorizationRequestResolver delegado;

        ResolverConRegistro(ClientRegistrationRepository registros) {
            this.delegado = new DefaultOAuth2AuthorizationRequestResolver(registros,
                    OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI);
        }

        @Override
        public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
            return paraRegistro(request, delegado.resolve(request));
        }

        @Override
        public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
            return paraRegistro(request, delegado.resolve(request, clientRegistrationId));
        }

        private static OAuth2AuthorizationRequest paraRegistro(HttpServletRequest request, OAuth2AuthorizationRequest pedido) {
            if (pedido == null || request.getParameter("registro") == null) {
                return pedido;
            }
            String uri = pedido.getAuthorizationRequestUri()
                .replace("/protocol/openid-connect/auth?", "/protocol/openid-connect/registrations?");
            return OAuth2AuthorizationRequest.from(pedido).authorizationRequestUri(uri).build();
        }
    }
}

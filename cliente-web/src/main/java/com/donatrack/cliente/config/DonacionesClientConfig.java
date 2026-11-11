package com.donatrack.cliente.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.donatrack.cliente.web.PersonaActual;
import com.donatrack.cliente.web.PersonaActualCliente;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;

@Configuration
public class DonacionesClientConfig {

    /** Da el access token del usuario logueado y lo renueva con el refresh token cuando vence. */
    @Bean
    OAuth2AuthorizedClientManager authorizedClientManager(ClientRegistrationRepository registros,
            OAuth2AuthorizedClientRepository clientesAutorizados) {
        DefaultOAuth2AuthorizedClientManager manager = new DefaultOAuth2AuthorizedClientManager(registros, clientesAutorizados);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
            .authorizationCode()
            .refreshToken()
            .build());
        return manager;
    }

    /** Cada pedido sale con {@code Authorization: Bearer <token del usuario>}. Sin sesión, redirige al login. */
    @Bean
    RestClient donacionesRestClient(RestClient.Builder builder, @Value("${app.donaciones.url}") String baseUrl,
            OAuth2AuthorizedClientManager manager, OAuth2AuthorizedClientRepository clientesAutorizados) {
        OAuth2ClientHttpRequestInterceptor tokenDelUsuario = new OAuth2ClientHttpRequestInterceptor(manager);
        tokenDelUsuario.setClientRegistrationIdResolver(request -> SeguridadConfig.REGISTRO_KEYCLOAK);
        tokenDelUsuario.setAuthorizationFailureHandler(
            OAuth2ClientHttpRequestInterceptor.authorizationFailureHandler(clientesAutorizados));
        return builder.baseUrl(baseUrl).requestInterceptor(tokenDelUsuario).build();
    }

    @Bean
    PersonaActualCliente personaActualCliente(RestClient donacionesRestClient) {
        return () -> donacionesRestClient.get().uri("/personas/actual").retrieve().body(PersonaActual.class);
    }

}

package com.donaciones.serviciodonacionesydonantes.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_KEYCLOAK = "keycloak";

    @Bean
    public OpenAPI servicioDonacionesOpenApi(
            @Value("${keycloak.url-publica}") String urlKeycloak,
            @Value("${keycloak.realm}") String realm) {
        String oidc = urlKeycloak + "/realms/" + realm + "/protocol/openid-connect";
        return new OpenAPI()
            .info(new Info()
                .title("Servicio Donaciones y Donantes API")
                .version("v1")
                .description("Documentacion de endpoints del servicio de donaciones y donantes"))
            .components(new Components().addSecuritySchemes(ESQUEMA_KEYCLOAK, new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .description("Login con un usuario de Keycloak (realm " + realm + ")")
                .flows(new OAuthFlows().authorizationCode(new OAuthFlow()
                    .authorizationUrl(oidc + "/auth")
                    .tokenUrl(oidc + "/token")))))
            .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_KEYCLOAK));
    }
}

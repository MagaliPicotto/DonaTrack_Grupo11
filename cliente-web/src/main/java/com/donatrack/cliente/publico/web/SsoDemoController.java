package com.donatrack.cliente.publico.web;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.publico.vista.Toast;

/**
 * Solo mock. /oauth2/authorization/keycloak es el endpoint estándar de Spring Security (OAuth2 client):
 * cuando se integre Keycloak, este controller desaparece (perfil "api") y el botón "Continuar con Google" no cambia.
 */
@Controller
@Profile("!api")
public class SsoDemoController {

    static final String MENSAJE_SSO = "El inicio con Google se habilita cuando se integre el servicio de autenticación";

    @GetMapping("/oauth2/authorization/keycloak")
    public String continuarConGoogle(RedirectAttributes redirect) {
        redirect.addFlashAttribute(Toast.ATRIBUTO, Toast.info(MENSAJE_SSO));
        return "redirect:/login";
    }

}

package com.donatrack.cliente.publico.web;

import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.publico.api.AccesoApi;
import com.donatrack.cliente.publico.api.dto.UsuarioDemo;
import com.donatrack.cliente.publico.formularios.LoginForm;
import com.donatrack.cliente.publico.formularios.RecuperarForm;
import com.donatrack.cliente.publico.validacion.ValidadorFormularios;
import com.donatrack.cliente.publico.vista.Etiquetas;
import com.donatrack.cliente.publico.vista.Toast;
import com.donatrack.cliente.web.PanelesPorRol;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Inicio de sesión de demostración (sin selector de rol: el rol sale del usuario), cierre de sesión,
 * recuperación de contraseña y páginas de sesión expirada / sin permiso. No usa Spring Security:
 * el login real se hará con Keycloak (OAuth2 Authorization Code).
 */
@Controller
public class AccesoController {

    static final String MENSAJE_CREDENCIALES = "Correo o contraseña incorrectos";
    static final String MENSAJE_RECUPERACION =
            "Si el correo está registrado, te enviamos un enlace para restablecer la contraseña";

    private static final Etiquetas ETIQUETAS = new Etiquetas();

    private final AccesoApi acceso;

    public AccesoController(AccesoApi acceso) {
        this.acceso = acceso;
    }

    @GetMapping("/login")
    public String login(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new LoginForm());
        }
        return "publico/login";
    }

    @PostMapping("/login")
    public String ingresar(@ModelAttribute("form") LoginForm form, Model model, HttpServletRequest request,
                           RedirectAttributes redirect) {
        Map<String, String> errores = ValidadorFormularios.validarLogin(form);
        if (!errores.isEmpty()) {
            form.setContrasena(null);
            model.addAttribute("errores", errores);
            model.addAttribute(Toast.ATRIBUTO, Toast.error("Revisá los datos marcados para iniciar sesión."));
            return "publico/login";
        }
        Optional<UsuarioDemo> usuario = acceso.autenticar(form.getEmail(), form.getContrasena());
        form.setContrasena(null);
        if (usuario.isEmpty()) {
            model.addAttribute("errorCredenciales", MENSAJE_CREDENCIALES);
            model.addAttribute(Toast.ATRIBUTO, Toast.error(MENSAJE_CREDENCIALES + "."));
            return "publico/login";
        }
        HttpSession sesion = request.getSession();
        request.changeSessionId();
        sesion.setAttribute(NavegacionPublica.USUARIO_DEMO, usuario.get());
        redirect.addFlashAttribute(Toast.ATRIBUTO, Toast.exito("Ingresaste como " + usuario.get().nombre()
                + " (" + ETIQUETAS.rol(usuario.get().rol()) + ")"));
        // Al ingresar se abre directamente el panel del rol (boceto 7).
        return "redirect:" + PanelesPorRol.inicio(usuario.get().rol());
    }

    @PostMapping("/logout-demo")
    public String salir(HttpServletRequest request, RedirectAttributes redirect) {
        HttpSession sesion = request.getSession(false);
        if (sesion != null) {
            sesion.removeAttribute(NavegacionPublica.USUARIO_DEMO);
        }
        redirect.addFlashAttribute(Toast.ATRIBUTO, Toast.exito("Cerraste sesión"));
        return "redirect:/";
    }

    @GetMapping("/recuperar-contrasena")
    public String recuperar(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RecuperarForm());
        }
        return "publico/recuperar-contrasena";
    }

    @PostMapping("/recuperar-contrasena")
    public String solicitarRecuperacion(@ModelAttribute("form") RecuperarForm form, Model model,
                                        RedirectAttributes redirect) {
        Map<String, String> errores = ValidadorFormularios.validarRecuperacion(form);
        if (!errores.isEmpty()) {
            model.addAttribute("errores", errores);
            model.addAttribute(Toast.ATRIBUTO, Toast.error("Revisá el correo ingresado."));
            return "publico/recuperar-contrasena";
        }
        acceso.solicitarRecuperacion(form.getEmail().trim());
        redirect.addFlashAttribute("enviado", true);
        redirect.addFlashAttribute(Toast.ATRIBUTO, Toast.info(MENSAJE_RECUPERACION));
        return "redirect:/recuperar-contrasena";
    }

    @GetMapping("/sesion-expirada")
    public String sesionExpirada() {
        return "publico/sesion-expirada";
    }

    @GetMapping("/sin-permiso")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String sinPermiso() {
        return "publico/sin-permiso";
    }

}

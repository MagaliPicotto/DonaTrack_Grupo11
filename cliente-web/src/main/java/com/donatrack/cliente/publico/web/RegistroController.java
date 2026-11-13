package com.donatrack.cliente.publico.web;

import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.publico.api.RegistroApi;
import com.donatrack.cliente.publico.formularios.RegistroBaseForm;
import com.donatrack.cliente.publico.formularios.RegistroEntidadForm;
import com.donatrack.cliente.publico.formularios.RegistroHumanoForm;
import com.donatrack.cliente.publico.formularios.RegistroJuridicoForm;
import com.donatrack.cliente.publico.validacion.ValidadorFormularios;
import com.donatrack.cliente.publico.vista.ErrorCampo;
import com.donatrack.cliente.publico.vista.Toast;

/** Registro público (R1.ii y R3): donante persona humana, donante persona jurídica y entidad beneficiaria. */
@Controller
public class RegistroController {

    static final String VISTA_HUMANO = "publico/registro/donante-humano";
    static final String VISTA_JURIDICO = "publico/registro/donante-juridico";
    static final String VISTA_ENTIDAD = "publico/registro/entidad";

    static final String MENSAJE_CUENTA_CREADA = "¡Listo! Creamos tu cuenta. Ya podés iniciar sesión";
    static final String MENSAJE_ENTIDAD_PENDIENTE = "¡Listo! Recibimos la solicitud de la entidad. "
            + "Queda pendiente hasta que una persona administradora la valide; te avisaremos por correo";

    private final RegistroApi registro;

    public RegistroController(RegistroApi registro) {
        this.registro = registro;
    }

    @GetMapping("/registro")
    public String elegirTipo() {
        return "publico/registro/index";
    }

    @GetMapping("/registro/donante-humano")
    public String formularioHumano(Model model) {
        model.addAttribute("form", new RegistroHumanoForm());
        return VISTA_HUMANO;
    }

    @PostMapping("/registro/donante-humano")
    public String registrarHumano(@ModelAttribute("form") RegistroHumanoForm form, Model model,
                                  RedirectAttributes redirect) {
        Map<String, String> errores = ValidadorFormularios.validarHumano(form);
        if (!errores.isEmpty()) {
            return mostrarErrores(VISTA_HUMANO, form, errores, model);
        }
        registro.registrarDonanteHumano(form);
        redirect.addFlashAttribute(Toast.ATRIBUTO, Toast.exito(MENSAJE_CUENTA_CREADA));
        return "redirect:/login";
    }

    @GetMapping("/registro/donante-juridico")
    public String formularioJuridico(Model model) {
        model.addAttribute("form", new RegistroJuridicoForm());
        return VISTA_JURIDICO;
    }

    @PostMapping("/registro/donante-juridico")
    public String registrarJuridico(@ModelAttribute("form") RegistroJuridicoForm form, Model model,
                                    RedirectAttributes redirect) {
        form.compactarRepresentantes();
        Map<String, String> errores = ValidadorFormularios.validarJuridico(form);
        if (!errores.isEmpty()) {
            return mostrarErrores(VISTA_JURIDICO, form, errores, model);
        }
        registro.registrarDonanteJuridico(form);
        redirect.addFlashAttribute(Toast.ATRIBUTO, Toast.exito(MENSAJE_CUENTA_CREADA));
        return "redirect:/login";
    }

    @GetMapping("/registro/entidad")
    public String formularioEntidad(Model model) {
        model.addAttribute("form", new RegistroEntidadForm());
        return VISTA_ENTIDAD;
    }

    @PostMapping("/registro/entidad")
    public String registrarEntidad(@ModelAttribute("form") RegistroEntidadForm form, Model model,
                                   RedirectAttributes redirect) {
        form.compactarRepresentantes();
        Map<String, String> errores = ValidadorFormularios.validarEntidad(form);
        if (!errores.isEmpty()) {
            return mostrarErrores(VISTA_ENTIDAD, form, errores, model);
        }
        registro.registrarEntidad(form);
        redirect.addFlashAttribute(Toast.ATRIBUTO, Toast.exito(MENSAJE_ENTIDAD_PENDIENTE));
        return "redirect:/login";
    }

    private static String mostrarErrores(String vista, RegistroBaseForm form, Map<String, String> errores, Model model) {
        form.limpiarContrasenas();
        model.addAttribute("errores", errores);
        model.addAttribute("resumenErrores", ErrorCampo.de(errores));
        model.addAttribute(Toast.ATRIBUTO, Toast.error("No pudimos crear la cuenta: revisá los "
                + errores.size() + (errores.size() == 1 ? " dato marcado." : " datos marcados.")));
        return vista;
    }

}

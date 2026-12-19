package com.donatrack.cliente.web.autenticacion;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.ClienteAutenticacion;
import com.donatrack.cliente.seguridad.ErrorServicioException;
import com.donatrack.cliente.seguridad.RenovadorTokens;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.ui.Ui.ItemTab;
import com.donatrack.cliente.ui.Ui.Opcion;

/**
 * Pantallas de acceso: login (el POST lo procesa Spring Security), registro de donantes y entidades, recuperación y
 * cambio de contraseña. Todo pasa por servicio-autenticacion.
 */
@Controller
public class AutenticacionController {

    private static final int MINIMO_CONTRASENA = 8;
    private static final String LINK_INVALIDO =
        "El link para restablecer la contraseña es inválido, venció o ya se usó. Pedí uno nuevo.";

    private final ClienteAutenticacion autenticacion;
    private final RenovadorTokens renovadorTokens;
    private final ConexionDonaciones donaciones;

    public AutenticacionController(ClienteAutenticacion autenticacion, RenovadorTokens renovadorTokens,
            ConexionDonaciones donaciones) {
        this.autenticacion = autenticacion;
        this.renovadorTokens = renovadorTokens;
        this.donaciones = donaciones;
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error, @RequestParam(required = false) String caido,
            @RequestParam(required = false) String vencida, @RequestParam(required = false) String google, Model model) {
        if (UsuarioActual.obtener() != null) {
            return "redirect:/";
        }
        if (error != null) {
            model.addAttribute("error", "Email o contraseña incorrectos.");
        } else if (caido != null) {
            model.addAttribute("error", "No pudimos validar tu usuario en este momento. Probá de nuevo en unos minutos.");
        } else if (vencida != null) {
            model.addAttribute("aviso", "Tu sesión venció. Iniciá sesión de nuevo.");
        } else if ("no-disponible".equals(google)) {
            model.addAttribute("aviso", "Por ahora no se puede iniciar sesión con Google. Ingresá con tu email y contraseña.");
        } else if ("cancelado".equals(google)) {
            model.addAttribute("aviso", "No se completó el inicio de sesión con Google.");
        } else if ("error".equals(google)) {
            model.addAttribute("error", "No pudimos iniciar sesión con Google. Probá de nuevo.");
        }
        return "autenticacion/login";
    }

    @GetMapping("/registro")
    public String registro() {
        return "autenticacion/registro";
    }

    @GetMapping("/registro/donante")
    public String registroDonante(@RequestParam(required = false) String tipo, Model model) {
        opcionesDonante(model, tipo, "/registro/donante");
        return "autenticacion/registro-donante";
    }

    /**
     * Opciones del registro de donante (también al completar el registro tras entrar con Google): las pestañas de
     * persona humana o jurídica, que llevan a ruta?tipo=..., y los selects.
     */
    static void opcionesDonante(Model model, String tipo, String ruta) {
        model.addAttribute("tipoDonante", RegistroDonanteForm.tipoValido(tipo));
        model.addAttribute("tabsTipo", List.of(
            new ItemTab(RegistroDonanteForm.HUMANA, "Persona humana", "user", ruta + "?tipo=" + RegistroDonanteForm.HUMANA),
            new ItemTab(RegistroDonanteForm.JURIDICA, "Persona jurídica", "building", ruta + "?tipo=" + RegistroDonanteForm.JURIDICA)));
        model.addAttribute("generos", List.of(new Opcion("FEMENINO", "Femenino"), new Opcion("MASCULINO", "Masculino"),
            new Opcion("OTRO", "Otro")));
        model.addAttribute("tiposDocumento", List.of(new Opcion("DNI", "DNI"), new Opcion("PASAPORTE", "Pasaporte")));
        opcionesEntidad(model);
    }

    @PostMapping("/registro/donante")
    public String registrarDonante(@ModelAttribute RegistroDonanteForm form, Model model, RedirectAttributes redireccion) {
        String faltante = form.faltanteJuridica();
        if (faltante != null) {
            model.addAttribute("error", faltante);
            model.addAttribute("form", form);
            return registroDonante(form.tipo(), model);
        }
        return registrar("DONANTE", form, form.contrasena(), form.confirmacion(), form.datos(), model, redireccion,
            () -> registroDonante(form.tipo(), model));
    }

    @GetMapping("/registro/entidad")
    public String registroEntidad(Model model) {
        opcionesEntidad(model);
        return "autenticacion/registro-entidad";
    }

    static void opcionesEntidad(Model model) {
        model.addAttribute("tiposJuridicos", List.of(new Opcion("ONG", "ONG"), new Opcion("INSTITUCION", "Institución"),
            new Opcion("GUBERNAMENTAL", "Gubernamental"), new Opcion("EMPRESA", "Empresa")));
    }

    @PostMapping("/registro/entidad")
    public String registrarEntidad(@ModelAttribute RegistroEntidadForm form, Model model, RedirectAttributes redireccion) {
        return registrar("ENTIDAD_BENEFICIARIA", form, form.contrasena(), form.confirmacion(), form.datos(), model,
            redireccion, () -> registroEntidad(model));
    }

    /** Si algo falla vuelve al formulario con el error y los datos cargados (sin las contraseñas). */
    private String registrar(String tipo, Object form, String contrasena, String confirmacion, Map<String, Object> datos,
            Model model, RedirectAttributes redireccion, java.util.function.Supplier<String> volverAlFormulario) {
        String problema = validarContrasena(contrasena, confirmacion);
        if (problema == null) {
            // El registro lo hace donaciones (dueño de donantes y entidades), que le pide el usuario a autenticación.
            String ruta = "DONANTE".equals(tipo) ? "/registro/donantes" : "/registro/entidades";
            try {
                donaciones.sinAviso().postRequest(ruta, null, Map.of("contrasena", contrasena, "datos", datos), Object.class);
                redireccion.addFlashAttribute("exito", "¡Listo! Tu cuenta quedó creada. Ya podés iniciar sesión.");
                return "redirect:/login";
            } catch (ConexionException e) {
                problema = e.getMessage();
            }
        }
        model.addAttribute("error", problema);
        model.addAttribute("form", form);
        return volverAlFormulario.get();
    }

    @GetMapping("/recuperar-contrasena")
    public String recuperarContrasena() {
        return "autenticacion/recuperar-contrasena";
    }

    @PostMapping("/recuperar-contrasena")
    public String pedirRecuperacion(@RequestParam String email, Model model) {
        try {
            autenticacion.recuperarContrasena(email);
            model.addAttribute("exito", "Si el email tiene una cuenta, te enviamos un link para elegir una contraseña "
                + "nueva. Revisá tu correo.");
        } catch (ErrorServicioException e) {
            model.addAttribute("error", e.getMessage());
        }
        return "autenticacion/recuperar-contrasena";
    }

    /** Página del link que llega por mail al pedir la recuperación. */
    @GetMapping("/restablecer-contrasena")
    public String restablecerContrasena(@RequestParam(required = false) String token, Model model) {
        model.addAttribute("token", token);
        if (token == null || token.isBlank()) {
            model.addAttribute("error", LINK_INVALIDO);
        }
        return "autenticacion/restablecer-contrasena";
    }

    @PostMapping("/restablecer-contrasena")
    public String restablecerContrasena(@RequestParam String token, @RequestParam String contrasenaNueva,
            @RequestParam String confirmacion, Model model, RedirectAttributes redireccion) {
        String problema = validarContrasena(contrasenaNueva, confirmacion);
        if (problema == null) {
            try {
                autenticacion.restablecerContrasena(token, contrasenaNueva);
                redireccion.addFlashAttribute("exito", "Tu contraseña se cambió. Ya podés iniciar sesión con la nueva.");
                return "redirect:/login";
            } catch (ErrorServicioException e) {
                problema = e.getMessage();
            }
        }
        model.addAttribute("token", token);
        model.addAttribute("error", problema);
        return "autenticacion/restablecer-contrasena";
    }

    @GetMapping("/cuenta/cambiar-contrasena")
    public String cambiarContrasena(Model model) {
        UsuarioWeb usuario = UsuarioActual.obtener();
        model.addAttribute("obligatorio", usuario != null && usuario.isDebeCambiarContrasena());
        return "autenticacion/cambiar-contrasena";
    }

    @PostMapping("/cuenta/cambiar-contrasena")
    public String cambiarContrasena(@RequestParam String contrasenaActual, @RequestParam String contrasenaNueva,
            @RequestParam String confirmacion, Model model, RedirectAttributes redireccion) {
        UsuarioWeb usuario = UsuarioActual.obtener();
        String problema = validarContrasena(contrasenaNueva, confirmacion);
        if (problema == null) {
            try {
                autenticacion.cambiarContrasena(renovadorTokens.tokenVigente(usuario), contrasenaActual, contrasenaNueva);
                usuario.contrasenaCambiada();
                redireccion.addFlashAttribute("exito", "Tu contraseña se cambió correctamente.");
                return "redirect:/";
            } catch (ErrorServicioException e) {
                problema = e.esNoAutorizado() ? "La contraseña actual es incorrecta." : e.getMessage();
            }
        }
        model.addAttribute("error", problema);
        model.addAttribute("obligatorio", usuario.isDebeCambiarContrasena());
        return "autenticacion/cambiar-contrasena";
    }

    private static String validarContrasena(String contrasena, String confirmacion) {
        if (contrasena == null || contrasena.length() < MINIMO_CONTRASENA) {
            return "La contraseña debe tener al menos " + MINIMO_CONTRASENA + " caracteres.";
        }
        if (!contrasena.equals(confirmacion)) {
            return "Las contraseñas no coinciden.";
        }
        return null;
    }
}

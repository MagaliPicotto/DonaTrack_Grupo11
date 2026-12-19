package com.donatrack.cliente.web.autenticacion;

import java.util.function.Supplier;

import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.seguridad.ErrorServicioException;
import com.donatrack.cliente.seguridad.IngresoConGoogle;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.PanelesPorRol;
import com.donatrack.cliente.web.admin.AdminApiRest;
import com.donatrack.cliente.web.admin.DonanteForm;
import com.donatrack.cliente.web.admin.EntidadForm;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Iniciar sesión con Google y, si es la primera vez, completar el registro: elegir si es donante o entidad y cargar sus
 * datos (sin contraseña; el email es el de Google). Ver {@link IngresoConGoogle}.
 */
@Controller
public class IngresoGoogleController {

    private final IngresoConGoogle ingreso;
    private final ConexionDonaciones donaciones;

    public IngresoGoogleController(IngresoConGoogle ingreso, ConexionDonaciones donaciones) {
        this.ingreso = ingreso;
        this.donaciones = donaciones;
    }

    // ------------------------------------------------------------ ir a Google y volver

    @GetMapping("/login/google")
    public String irAGoogle(HttpServletRequest pedido) {
        try {
            return "redirect:" + ingreso.urlDeInicio(pedido);
        } catch (ErrorServicioException e) {
            return e.getEstado() == 404 ? "redirect:/login?google=no-disponible" : "redirect:/login?caido";
        }
    }

    @GetMapping("/login/google/vuelta")
    public String vueltaDeGoogle(@RequestParam(required = false) String code, @RequestParam(required = false) String state,
            @RequestParam(required = false) String error, HttpServletRequest pedido, HttpServletResponse respuesta) {
        if (error != null || code == null) {
            return "redirect:/login?google=cancelado";
        }
        try {
            UsuarioWeb usuario = ingreso.ingresar(code, state, pedido, respuesta);
            return "redirect:" + PanelesPorRol.inicio(usuario.getRol());
        } catch (IngresoConGoogle.EstadoInvalidoException e) {
            return "redirect:/login?google=error";
        } catch (ErrorServicioException e) {
            return e.esNoAutorizado() || e.getEstado() == 400 ? "redirect:/login?google=error" : "redirect:/login?caido";
        } catch (AuthenticationServiceException e) {
            return "redirect:/login?caido";
        }
    }

    // ------------------------------------------------------------ completar el registro

    @GetMapping("/registro/completar")
    public String completar(Model model) {
        modoCompletar(model);
        return "autenticacion/registro";
    }

    @GetMapping("/registro/completar/donante")
    public String completarDonante(@RequestParam(required = false) String tipo, Model model) {
        DonanteForm form = AutenticacionController.nuevoDonante(tipo);
        form.setCorreo(emailCuenta());
        return formularioDonante(model, form);
    }

    @PostMapping("/registro/completar/donante")
    public String completarDonante(@ModelAttribute("form") DonanteForm form, @RequestParam(required = false) String accion,
            Model model, HttpServletRequest pedido, HttpServletResponse respuesta, RedirectAttributes redireccion) {
        form.setTipo(DonanteForm.tipoValido(form.getTipo()));
        form.setCorreo(emailCuenta());
        if (AutenticacionController.agregarRepresentante(form, accion)
                || AutenticacionController.conErrores(form.errores(), model)) {
            return formularioDonante(model, form);
        }
        return completar("/registro/completar/donante", AdminApiRest.cuerpoDonante(form), model, pedido, respuesta,
            redireccion, () -> formularioDonante(model, form));
    }

    @GetMapping("/registro/completar/entidad")
    public String completarEntidad(Model model) {
        EntidadForm form = new EntidadForm();
        form.setCorreo(emailCuenta());
        return formularioEntidad(model, form);
    }

    @PostMapping("/registro/completar/entidad")
    public String completarEntidad(@ModelAttribute("form") EntidadForm form, Model model, HttpServletRequest pedido,
            HttpServletResponse respuesta, RedirectAttributes redireccion) {
        form.setCorreo(emailCuenta());
        if (AutenticacionController.conErrores(form.errores(), model)) {
            return formularioEntidad(model, form);
        }
        return completar("/registro/completar/entidad", AdminApiRest.cuerpoEntidad(form), model, pedido, respuesta,
            redireccion, () -> formularioEntidad(model, form));
    }

    private static String formularioDonante(Model model, DonanteForm form) {
        modoCompletar(model);
        return AutenticacionController.formularioDonante(model, form, "/registro/completar/donante");
    }

    private static String formularioEntidad(Model model, EntidadForm form) {
        modoCompletar(model);
        return AutenticacionController.formularioEntidad(model, form);
    }

    /**
     * Donaciones crea la persona y le pide a autenticación el rol. Después se renuevan los tokens (los nuevos ya traen
     * el rol) y entra a su área. Si algo falla vuelve al formulario con el error y los datos cargados.
     */
    private String completar(String ruta, Object datos, Model model, HttpServletRequest pedido,
            HttpServletResponse respuesta, RedirectAttributes redireccion, Supplier<String> volverAlFormulario) {
        try {
            donaciones.sinAviso().postRequest(ruta, null, datos, Object.class);
        } catch (ConexionException e) {
            model.addAttribute("error", e.getMessage());
            return volverAlFormulario.get();
        }
        try {
            UsuarioWeb usuario = ingreso.renovarSesion(pedido, respuesta);
            Avisos.avisar(redireccion, "success", "¡Listo! Tu cuenta quedó creada.", "Ya podés usar DonaTrack.");
            return "redirect:" + PanelesPorRol.inicio(usuario.getRol());
        } catch (ErrorServicioException | AuthenticationServiceException e) {
            // La cuenta quedó creada, pero la sesión no se pudo renovar: que vuelva a entrar con Google.
            SecurityContextHolder.clearContext();
            HttpSession sesion = pedido.getSession(false);
            if (sesion != null) {
                sesion.invalidate();
            }
            redireccion.addFlashAttribute("exito", "Tu cuenta quedó creada. Volvé a entrar con Google.");
            return "redirect:/login";
        }
    }

    private static void modoCompletar(Model model) {
        model.addAttribute("completando", true);
        model.addAttribute("emailCuenta", emailCuenta());
    }

    private static String emailCuenta() {
        UsuarioWeb usuario = UsuarioActual.obtener();
        return usuario == null ? null : usuario.getEmail();
    }
}

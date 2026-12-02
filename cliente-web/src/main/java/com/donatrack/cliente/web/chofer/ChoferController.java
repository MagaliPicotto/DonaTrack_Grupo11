package com.donatrack.cliente.web.chofer;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;
import com.donatrack.cliente.web.admin.AdminRutasController;

import jakarta.servlet.http.HttpSession;

/**
 * Panel del chofer (bocetos 59 a 61) con datos reales: sus camiones (en los que el admin lo habilitó), la ruta de hoy
 * del camión que maneja y la hoja de ruta con «Iniciar ruta». Si está habilitado en varios camiones, elige con cuál
 * sale; la elección queda en la sesión.
 */
@Controller
public class ChoferController {

    static final String CAMION_ELEGIDO = "patenteChofer";
    private static final String HOJA = "redirect:/chofer/hoja-de-ruta";

    private final ChoferApi api;

    public ChoferController(ChoferApi api) {
        this.api = api;
    }

    @GetMapping("/chofer")
    public String inicio(Model model, HttpSession sesion) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasChofer("rutas"));
        List<String> patentes = api.patentes();
        model.addAttribute("patentes", patentes);
        String patente = camionElegido(patentes, sesion);
        model.addAttribute("patente", patente);
        if (patente != null) {
            model.addAttribute("ruta", api.rutaDeHoy(patente).orElse(null));
        }
        return "chofer/inicio";
    }

    /** Con varios camiones habilitados: elige con cuál sale hoy (solo entre los suyos). */
    @PostMapping("/chofer/camion")
    public String elegirCamion(@RequestParam String patente, HttpSession sesion, RedirectAttributes redirect) {
        if (!api.patentes().contains(patente)) {
            Avisos.avisar(redirect, "danger", "Ese camión no está entre los tuyos.", "Elegí uno de la lista.");
            return "redirect:/chofer";
        }
        sesion.setAttribute(CAMION_ELEGIDO, patente);
        return "redirect:/chofer";
    }

    @PostMapping("/chofer/camion/cambiar")
    public String cambiarCamion(HttpSession sesion) {
        sesion.removeAttribute(CAMION_ELEGIDO);
        return "redirect:/chofer";
    }

    @GetMapping("/chofer/hoja-de-ruta")
    public String hojaDeRuta(Model model, HttpSession sesion) {
        String patente = camionElegido(api.patentes(), sesion);
        if (patente == null) {
            return "redirect:/chofer";
        }
        Optional<RutaDetalle> ruta = api.rutaDeHoy(patente);
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasChofer("hoja"));
        model.addAttribute("patente", patente);
        model.addAttribute("ruta", ruta.orElse(null));
        // El recorrido en el mapa: la línea sale del camión y sigue las paradas en orden.
        model.addAttribute("datosMapa", ruta.map(r -> List.of(AdminRutasController.paraMapa(r))).orElse(List.of()));
        String yo = api.idChofer();
        // La inició otro chofer: la ve, pero no la opera (el admin puede pasársela).
        model.addAttribute("deOtroChofer", ruta.map(r -> r.idChofer() != null && !r.idChofer().equals(yo)).orElse(false));
        return "chofer/hoja-de-ruta";
    }

    @PostMapping("/chofer/hoja-de-ruta/iniciar")
    public String iniciar(HttpSession sesion, RedirectAttributes redirect) {
        String patente = camionElegido(api.patentes(), sesion);
        if (patente == null) {
            return "redirect:/chofer";
        }
        try {
            api.iniciar(patente);
        } catch (ConexionException e) {
            if (e.getEstado() == 409) {
                Avisos.avisar(redirect, "warning", "Esta ruta ya la inició otro chofer.",
                        "Si tenés que seguirla vos, pedile al administrador que te la pase.");
            } else {
                Avisos.avisar(redirect, "danger", "No se pudo iniciar la ruta.", e.getMessage());
            }
            return HOJA;
        }
        try {
            api.siguiente(patente);   // sale hacia la primera parada
        } catch (ConexionException e) {
            // Queda iniciada sin parada actual: la hoja ofrece «Ir a la primera parada».
        }
        Avisos.avisar(redirect, "success", "Ruta del camión " + patente + " iniciada.",
                "Las entidades ya ven que el camión está en camino. Ellas confirman cada entrega con una foto.");
        return HOJA;
    }

    /**
     * Pasa a la siguiente parada. {@code desde} es la parada que mostraba la hoja: si ya no coincide (doble clic, otra
     * pestaña, volver atrás) no avanza, para no saltear paradas.
     */
    @PostMapping("/chofer/hoja-de-ruta/siguiente")
    public String siguiente(@RequestParam(defaultValue = "-1") int desde, HttpSession sesion, RedirectAttributes redirect) {
        String patente = camionElegido(api.patentes(), sesion);
        if (patente == null) {
            return "redirect:/chofer";
        }
        Optional<RutaDetalle> ruta = api.rutaDeHoy(patente);
        if (ruta.isEmpty() || ruta.get().paradaActual() != desde || ruta.get().enLaUltima() || ruta.get().finalizada()) {
            return HOJA;
        }
        try {
            api.siguiente(patente);
        } catch (ConexionException e) {
            if (e.getEstado() == 409) {
                Avisos.avisar(redirect, "warning", "Esta ruta la sigue otro chofer.",
                        "Si tenés que seguirla vos, pedile al administrador que te la pase.");
            } else {
                Avisos.avisar(redirect, "danger", "No se pudo pasar a la siguiente parada.", e.getMessage());
            }
        }
        return HOJA;
    }

    /** Termina el recorrido, después de la última parada. Las entidades siguen confirmando cada entrega. */
    @PostMapping("/chofer/hoja-de-ruta/finalizar")
    public String finalizar(HttpSession sesion, RedirectAttributes redirect) {
        String patente = camionElegido(api.patentes(), sesion);
        if (patente == null) {
            return "redirect:/chofer";
        }
        try {
            api.finalizar(patente);
        } catch (ConexionException e) {
            if (e.getEstado() == 409) {
                Avisos.avisar(redirect, "warning", "Todavía no se puede finalizar el recorrido.",
                        "Tenés que pasar por todas las paradas, y la ruta tiene que ser tuya.");
            } else {
                Avisos.avisar(redirect, "danger", "No se pudo finalizar el recorrido.", e.getMessage());
            }
            return HOJA;
        }
        Avisos.avisar(redirect, "success", "Recorrido terminado.",
                "Las entidades que todavía no respondieron pueden confirmar la entrega o avisar que no la recibieron.");
        return HOJA;
    }

    /** El camión con el que sale: el único que tiene, o el que eligió (si sigue siendo suyo). */
    private static String camionElegido(List<String> patentes, HttpSession sesion) {
        if (patentes.size() == 1) {
            return patentes.get(0);
        }
        Object elegido = sesion.getAttribute(CAMION_ELEGIDO);
        return elegido instanceof String p && patentes.contains(p) ? p : null;
    }
}

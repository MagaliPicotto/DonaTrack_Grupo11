package com.donatrack.cliente.web.chofer;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.chofer.RutasDemo.Parada;
import com.donatrack.cliente.web.chofer.RutasDemo.Ruta;

import jakarta.servlet.http.HttpSession;

/**
 * Panel del chofer (bocetos 59 a 61): rutas del día y hoja de ruta con «Iniciar ruta», «Marcar entregada»
 * en cada parada y «Finalizar ruta» cuando están todas entregadas.
 */
@Controller
public class ChoferController {

    private static final String HOJA = "redirect:/chofer/hoja-de-ruta";

    @GetMapping("/chofer")
    public String rutasDelDia(Model model, HttpSession sesion) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasChofer("rutas"));
        model.addAttribute("ruta", RutasDemo.rutaDelChofer());
        model.addAttribute("estado", RutasDemo.de(sesion).estado());
        return "chofer/inicio";
    }

    @GetMapping("/chofer/hoja-de-ruta")
    public String hojaDeRuta(Model model, HttpSession sesion) {
        RutasDemo avance = RutasDemo.de(sesion);
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasChofer("hoja"));
        model.addAttribute("ruta", RutasDemo.rutaDelChofer());
        model.addAttribute("estado", avance.estado());
        model.addAttribute("entregadas", avance.entregadas());
        model.addAttribute("todasEntregadas", avance.todasEntregadas());
        return "chofer/hoja-de-ruta";
    }

    @PostMapping("/chofer/hoja-de-ruta/iniciar")
    public String iniciar(HttpSession sesion, RedirectAttributes redirect) {
        Ruta ruta = RutasDemo.rutaDelChofer();
        if (RutasDemo.de(sesion).iniciar()) {
            Avisos.avisar(redirect, "success", "Ruta " + ruta.codigo() + " iniciada.",
                    "Avisamos a las entidades que el camión está en camino. Marcá cada parada al entregar.");
        } else {
            Avisos.avisar(redirect, "warning", "La ruta ya estaba iniciada.", null);
        }
        return HOJA;
    }

    @PostMapping("/chofer/hoja-de-ruta/paradas/{orden}/entregada")
    public String marcarEntregada(@PathVariable int orden, HttpSession sesion, RedirectAttributes redirect) {
        Parada parada = RutasDemo.de(sesion).marcarEntregada(orden).orElse(null);
        if (parada == null) {
            Avisos.avisar(redirect, "warning", "Primero iniciá la ruta.", "Las entregas se marcan con la ruta en curso.");
        } else {
            Avisos.avisar(redirect, "success", parada.codigoDonacion() + " entregada en " + parada.entidad() + ".",
                    "La entidad confirma la recepción con una foto.");
        }
        return HOJA;
    }

    @PostMapping("/chofer/hoja-de-ruta/finalizar")
    public String finalizar(HttpSession sesion, RedirectAttributes redirect) {
        Ruta ruta = RutasDemo.rutaDelChofer();
        if (RutasDemo.de(sesion).finalizar()) {
            Avisos.avisar(redirect, "success", "Ruta " + ruta.codigo() + " finalizada.", "¡Buen viaje de regreso al depósito!");
        } else {
            Avisos.avisar(redirect, "warning", "Todavía hay paradas sin entregar.", "Marcá todas las entregas antes de finalizar la ruta.");
        }
        return HOJA;
    }

}

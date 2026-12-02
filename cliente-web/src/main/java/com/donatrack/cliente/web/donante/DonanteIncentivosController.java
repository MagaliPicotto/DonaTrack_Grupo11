package com.donatrack.cliente.web.donante;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.donante.DonanteApi.Incentivos;
import com.donatrack.cliente.web.donante.DonanteApi.Ranking;

/**
 * Incentivos del donante (R7): categoría, misión actual, misiones disponibles, insignias obtenidas y por obtener,
 * ranking del último mes cerrado y la visibilidad de sus insignias. Todo sale de servicio-incentivos.
 */
@Controller
@RequestMapping("/donante")
public class DonanteIncentivosController {

    private final DonanteApi api;

    public DonanteIncentivosController(DonanteApi api) {
        this.api = api;
    }

    @GetMapping("/incentivos")
    public String incentivos(Model model) {
        Incentivos datos = api.incentivos();
        Ranking ranking = api.ranking();
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("incentivos"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Incentivos", "/donante/incentivos", true)));
        model.addAttribute("tienePerfil", datos.tienePerfil());
        model.addAttribute("categoria", datos.categoria());
        model.addAttribute("misionActual", datos.misionActual());
        model.addAttribute("misionesCompletadas", datos.obtenidas());
        model.addAttribute("insigniasBloqueadas", datos.bloqueadas());
        model.addAttribute("misionesDisponibles", datos.disponibles());
        model.addAttribute("insigniasVisibles", datos.insigniasVisibles());
        model.addAttribute("periodoRanking", ranking.periodo());
        model.addAttribute("puestoRanking", ranking.puesto());
        model.addAttribute("top3", ranking.top3());
        // Las insignias son de personas humanas (enunciado R7).
        model.addAttribute("esPersonaHumana", api.esPersonaHumana());
        return "donante/incentivos";
    }

    /** Interruptor «Mostrar mis insignias a otros usuarios» (PATCH /perfiles-incentivos/{id}/visibilidad-insignias). */
    @PostMapping("/incentivos/visibilidad")
    public String cambiarVisibilidad(@RequestParam boolean visibles, RedirectAttributes redirect) {
        try {
            api.cambiarVisibilidadInsignias(visibles);
        } catch (ConexionException e) {
            Avisos.avisar(redirect, "danger", "No se cambió la visibilidad.", e.getMessage());
            return "redirect:/donante/incentivos";
        }
        Avisos.avisar(redirect, "success", visibles ? "Tus insignias son públicas." : "Ocultaste tus insignias.",
                visibles ? "Otros usuarios pueden verlas en tu perfil." : "Solo vos podés verlas.");
        return "redirect:/donante/incentivos";
    }
}

package com.donatrack.cliente.web.donante;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.Avisos;
import com.donatrack.cliente.web.NavegacionAreas;

import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/donante")
public class DonanteIncentivosController {

    static final String INSIGNIAS_PUBLICAS = "donante.insigniasPublicas";
    static final String INSIGNIAS_OCULTAS = "donante.insigniasOcultas";

    @GetMapping("/incentivos")
    public String incentivos(Model model, HttpSession sesion) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("incentivos"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Incentivos", "/donante/incentivos", true)));
        model.addAttribute("categoria", "Colaborador");
        model.addAttribute("misionActual", new MisionMock(
                "Hábil donador",
                "Completá 5 donaciones para alcanzar esta insignia.",
                3,
                5,
                "Donante constante"));
        model.addAttribute("misionesCompletadas", List.of(
                new InsigniaMock("Primer aporte", "Registraste tu primera donación.", "heart", "success"),
                new InsigniaMock("Red solidaria", "Ayudaste a más de una entidad.", "users", "info"),
                new InsigniaMock("Corazón constante", "Donaste tres meses seguidos.", "clock", "success")));
        model.addAttribute("insigniasBloqueadas", List.of(
                new InsigniaMock("Mil kilos", "Acumulá 1.000 kg donados.", "package", "neutral"),
                new InsigniaMock("Abrigo solidario", "Doná 10 prendas de abrigo.", "shield", "neutral")));
        model.addAttribute("puestoRanking", 2);
        model.addAttribute("top3", List.of(
                new PosicionMock(1, "Arcos Plateados S.A.", 18, 1240, false),
                new PosicionMock(2, "Ana Pérez (vos)", 14, 310, true),
                new PosicionMock(3, "Fundación Manos Abiertas", 11, 640, false)));
        model.addAttribute("insigniasOcultas", ocultas(sesion));
        model.addAttribute("misionesDisponibles", List.of(
                new MisionMock("Nuevos vínculos", "Ayudá a una entidad que todavía no recibió tus donaciones.", 0, 1, "Puente solidario"),
                new MisionMock("Aporte sostenido", "Realizá 3 donaciones durante el mes.", 1, 3, "Compromiso solidario")));
        model.addAttribute("insigniasVisibles", !Boolean.FALSE.equals(sesion.getAttribute(INSIGNIAS_PUBLICAS)));
        model.addAttribute("esPersonaHumana", true);
        return "donante/incentivos";
    }

    /** Interruptor «Mostrar mis insignias a otros usuarios» (boceto 20). Estado de demostración en la sesión. */
    @PostMapping("/incentivos/visibilidad")
    public String cambiarVisibilidad(@RequestParam boolean visibles, HttpSession sesion, RedirectAttributes redirect) {
        sesion.setAttribute(INSIGNIAS_PUBLICAS, visibles);
        Avisos.avisar(redirect, "success", visibles ? "Tus insignias son públicas." : "Ocultaste tus insignias.",
                visibles ? "Otros usuarios pueden verlas en tu perfil." : "Solo vos podés verlas.");
        return "redirect:/donante/incentivos";
    }

    /** Interruptor de cada insignia obtenida. */
    @PostMapping("/incentivos/insignias")
    public String cambiarInsignia(@RequestParam String insignia, @RequestParam boolean visible,
                                  HttpSession sesion, RedirectAttributes redirect) {
        Set<String> ocultas = new HashSet<>(ocultas(sesion));
        if (visible) {
            ocultas.remove(insignia);
        } else {
            ocultas.add(insignia);
        }
        sesion.setAttribute(INSIGNIAS_OCULTAS, ocultas);
        Avisos.avisar(redirect, "success", "«" + insignia + "» " + (visible ? "ahora es visible." : "quedó oculta."), null);
        return "redirect:/donante/incentivos";
    }

    @SuppressWarnings("unchecked")
    private static Set<String> ocultas(HttpSession sesion) {
        Object valor = sesion.getAttribute(INSIGNIAS_OCULTAS);
        return valor instanceof Set<?> conjunto ? (Set<String>) conjunto : Set.of();
    }

    public record PosicionMock(int puesto, String donante, int donaciones, int kilos, boolean propio) {
    }

    public record MisionMock(String titulo, String descripcion, int progreso, int objetivo, String insignia) {
    }

    public record InsigniaMock(String nombre, String descripcion, String icono, String tono) {
    }
}

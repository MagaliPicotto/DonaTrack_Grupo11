package com.donatrack.cliente.web.donante;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.donatrack.cliente.ui.Ui.EnlaceNav;

@Controller
@RequestMapping("/donante")
public class DonanteIncentivosController {

    @GetMapping("/incentivos")
    public String incentivos(Model model) {
        model.addAttribute("navEnlaces", List.of(
                new EnlaceNav("Mis donaciones", "/donante/donaciones", false),
                new EnlaceNav("Incentivos", "/donante/incentivos", true),
                new EnlaceNav("Mi perfil", "/donante/perfil", false)));
        model.addAttribute("footerEnlaces", List.of(
                new EnlaceNav("Privacidad", "#", false),
                new EnlaceNav("Accesibilidad", "#", false),
                new EnlaceNav("Contacto", "#", false)));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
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
                new InsigniaMock("Red solidaria", "Ayudaste a más de una entidad.", "users", "info")));
        model.addAttribute("misionesDisponibles", List.of(
                new MisionMock("Nuevos vínculos", "Ayudá a una entidad que todavía no recibió tus donaciones.", 0, 1, "Puente solidario"),
                new MisionMock("Aporte sostenido", "Realizá 3 donaciones durante el mes.", 1, 3, "Compromiso solidario")));
        model.addAttribute("insigniasVisibles", true);
        model.addAttribute("esPersonaHumana", true);
        return "donante/incentivos";
    }

    public record MisionMock(String titulo, String descripcion, int progreso, int objetivo, String insignia) {
    }

    public record InsigniaMock(String nombre, String descripcion, String icono, String tono) {
    }
}

package com.donatrack.cliente.web;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.ui.Ui.EnlaceNav;

@Controller
public class InicioController {

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("navEnlaces", List.of(
                new EnlaceNav("Mapa de Donaciones", "#", false),
                new EnlaceNav("Entidades Beneficiarias", "#", false)));
        model.addAttribute("footerEnlaces", List.of(
                new EnlaceNav("Privacidad", "#", false),
                new EnlaceNav("Accesibilidad", "#", false),
                new EnlaceNav("Contacto", "#", false)));
        model.addAttribute("estadisticas", List.of(
                new Estadistica("package", "2,847", "Donaciones Realizadas"),
                new Estadistica("building", "156", "Entidades Beneficiarias"),
                new Estadistica("users", "1,230", "Donantes Activos"),
                new Estadistica("trending-up", "15,400", "Kg de Alimentos")));
        return "publico/inicio";
    }

    public record Estadistica(String icono, String valor, String etiqueta) {
    }

}

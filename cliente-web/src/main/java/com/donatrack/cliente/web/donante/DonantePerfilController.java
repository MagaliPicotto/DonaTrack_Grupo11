package com.donatrack.cliente.web.donante;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.donatrack.cliente.ui.Ui.EnlaceNav;

@Controller
@RequestMapping("/donante")
public class DonantePerfilController {

    @GetMapping("/perfil")
    public String perfil(Model model) {
        model.addAttribute("navEnlaces", List.of(
                new EnlaceNav("Mis donaciones", "/donante/donaciones", false),
                new EnlaceNav("Incentivos", "/donante/incentivos", false),
                new EnlaceNav("Mi perfil", "/donante/perfil", true)));
        model.addAttribute("footerEnlaces", List.of(
                new EnlaceNav("Privacidad", "#", false),
                new EnlaceNav("Accesibilidad", "#", false),
                new EnlaceNav("Contacto", "#", false)));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Mi perfil", "/donante/perfil", true)));
        model.addAttribute("resumen", List.of(
                new Estadistica("package", 12, "Donaciones realizadas"),
                new Estadistica("package", 58, "Bienes donados"),
                new Estadistica("building", 7, "Organizaciones ayudadas"),
                new Estadistica("trending-up", 24, "Posición en el ranking")));
        model.addAttribute("evolucion", List.of(
                new MesMock("Junio", 1),
                new MesMock("Julio", 1),
                new MesMock("Agosto", 2),
                new MesMock("Septiembre", 2),
                new MesMock("Octubre", 3),
                new MesMock("Noviembre", 3)));
        model.addAttribute("comparacion", List.of(
                new ComparacionMock("Donaciones", "donaciones", 3, 3),
                new ComparacionMock("Bienes donados", "bienes", 14, 12),
                new ComparacionMock("Organizaciones ayudadas", "organizaciones", 2, 1)));
        model.addAttribute("organizaciones", List.of(
                new OrganizacionMock("Hogar San José", "Belgrano", 3),
                new OrganizacionMock("Comedor Los Pinos", "Villa Urquiza", 2),
                new OrganizacionMock("Comedor Manos Abiertas", "Saavedra", 2)));
        model.addAttribute("insignias", List.of("Primer aporte", "Red solidaria"));
        return "donante/perfil";
    }

    public record Estadistica(String icono, int valor, String etiqueta) {
    }

    public record MesMock(String mes, int donaciones) {
    }

    public record ComparacionMock(String etiqueta, String clave, int actual, int anterior) {
    }

    public record OrganizacionMock(String nombre, String ubicacion, int donaciones) {
    }
}

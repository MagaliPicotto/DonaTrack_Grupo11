package com.donatrack.cliente.web;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.ui.Ui.Columna;
import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.ItemTab;
import com.donatrack.cliente.ui.Ui.Opcion;

/** Páginas de muestra de los componentes de UI (guía viva para el equipo). */
@Controller
public class ComponentesController {

    @GetMapping("/componentes")
    public String catalogo(Model model) {
        model.addAttribute("navEnlaces", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Mis Donaciones", "/componentes", true),
                new EnlaceNav("Ranking", "/componentes", false)));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/", false),
                new EnlaceNav("Componentes", "/componentes", true)));
        model.addAttribute("footerEnlaces", List.of(
                new EnlaceNav("Privacidad", "#", false),
                new EnlaceNav("Accesibilidad", "#", false),
                new EnlaceNav("Contacto", "#", false)));
        model.addAttribute("tabs", List.of(
                new ItemTab("lista", "Lista", "filter", "#lista"),
                new ItemTab("tarjetas", "Tarjetas", "package", "#tarjetas")));
        model.addAttribute("chips", List.of(
                new ItemTab("todas", "Todas", null, "#todas"),
                new ItemTab("pendientes", "Pendientes", null, "#pendientes"),
                new ItemTab("entregadas", "Entregadas", null, "#entregadas")));
        model.addAttribute("listaPasos", List.of("Datos", "Bienes", "Confirmación"));
        model.addAttribute("categorias", List.of(
                new Opcion("alimentos", "Alimentos"),
                new Opcion("ropa", "Ropa"),
                new Opcion("higiene", "Higiene")));
        model.addAttribute("columnas", List.of(
                new Columna("donante", "Donante", null),
                new Columna("bien", "Bien", null),
                new Columna("fecha", "Fecha", "140px")));
        model.addAttribute("filas", List.of(
                Map.of("donante", "Ana Pérez", "bien", "50 paquetes de arroz", "fecha", "19/05/2026"),
                Map.of("donante", "Comedor Norte", "bien", "100 unidades de leche", "fecha", "20/05/2026")));
        return "componentes/index";
    }

    @GetMapping("/componentes/botones")
    public String botones() {
        return "componentes/botones";
    }

}

package com.donatrack.cliente.web;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class EjemploController {

    @GetMapping("/ejemplo")
    public String ejemplo(Model model) {
        model.addAttribute("filas", List.of(
                new FilaEjemplo("Ana Pérez", "Donante"),
                new FilaEjemplo("Comedor Norte", "Entidad")));
        return "ejemplo";
    }

    public record FilaEjemplo(String nombre, String tipo) {
    }

}

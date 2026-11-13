package com.donatrack.cliente.publico.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.publico.api.DonacionesPublicasApi;

/** Páginas públicas de consulta: mapa de donaciones entregadas (R2), galería de fotos (R1.i) e información legal (R1.iii). */
@Controller
public class PaginasPublicasController {

    static final int FOTOS_GALERIA = 24;

    private final DonacionesPublicasApi donaciones;

    public PaginasPublicasController(DonacionesPublicasApi donaciones) {
        this.donaciones = donaciones;
    }

    @GetMapping("/mapa")
    public String mapa(Model model) {
        model.addAttribute("puntos", donaciones.puntosMapa());
        return "publico/mapa";
    }

    @GetMapping("/galeria")
    public String galeria(Model model) {
        model.addAttribute("fotos", donaciones.fotosEntregas(FOTOS_GALERIA));
        return "publico/galeria";
    }

    @GetMapping("/legal")
    public String legal() {
        return "publico/legal";
    }

}

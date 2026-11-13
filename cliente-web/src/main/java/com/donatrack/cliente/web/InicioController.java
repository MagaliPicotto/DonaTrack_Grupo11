package com.donatrack.cliente.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.publico.api.DonacionesPublicasApi;
import com.donatrack.cliente.publico.api.RankingPublicoApi;
import com.donatrack.cliente.publico.api.dto.EstadisticasSistema;
import com.donatrack.cliente.publico.vista.Etiquetas;

/**
 * Landing pública (R1). Los enlaces de la navbar, el usuario de demostración y las etiquetas
 * los agrega com.donatrack.cliente.publico.web.NavegacionPublica.
 */
@Controller
public class InicioController {

    static final int DIAS_DESTACADAS = 30;
    static final int MAX_DESTACADAS = 6;
    static final int FOTOS_VISTA_PREVIA = 4;

    private static final Etiquetas ETIQUETAS = new Etiquetas();

    private final DonacionesPublicasApi donaciones;
    private final RankingPublicoApi ranking;

    public InicioController(DonacionesPublicasApi donaciones, RankingPublicoApi ranking) {
        this.donaciones = donaciones;
        this.ranking = ranking;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        EstadisticasSistema.Totales totales = donaciones.estadisticas().totales();
        model.addAttribute("estadisticas", List.of(
                new Estadistica("package", ETIQUETAS.miles(totales.donaciones()), "Donaciones realizadas"),
                new Estadistica("building", ETIQUETAS.miles(totales.organizacionesAyudadas()), "Organizaciones ayudadas"),
                new Estadistica("users", ETIQUETAS.miles(totales.donantesActivos()), "Donantes activos"),
                new Estadistica("trending-up", ETIQUETAS.miles(totales.bienesDonados()), "Bienes donados")));
        model.addAttribute("destacadas", donaciones.entregadasDesde(LocalDate.now().minusDays(DIAS_DESTACADAS)).stream()
                .limit(MAX_DESTACADAS)
                .toList());
        model.addAttribute("top3", ranking.top3DelMes());
        model.addAttribute("fotos", donaciones.fotosEntregas(FOTOS_VISTA_PREVIA));
        return "publico/inicio";
    }

    public record Estadistica(String icono, String valor, String etiqueta) {
    }

}

package com.donatrack.cliente.web.donante;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.donante.DonanteApi.Donacion;

/**
 * Inicio del donante: saludo, acceso a «Seguir entregas», indicadores (donaciones, entregadas, en camino) y las
 * últimas donaciones. Es el destino después del login.
 */
@Controller
public class DonanteInicioController {

    private static final int ULTIMAS = 5;

    private final DonanteApi api;

    public DonanteInicioController(DonanteApi api) {
        this.api = api;
    }

    @GetMapping("/donante")
    public String inicio(Model model) {
        List<Donacion> donaciones = api.donaciones(null, null, null);
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("inicio"));
        model.addAttribute("indicadores", List.of(
                new Indicador("package", "success", donaciones.size(), "Donaciones"),
                new Indicador("check-circle", "success", contar(donaciones, "entregada"), "Entregadas"),
                new Indicador("truck", "orange", contar(donaciones, "transito"), "En camino"),
                new Indicador("clock", "warning", contar(donaciones, "deposito") + contar(donaciones, "asignada")
                        + contar(donaciones, "lista"), "En depósito o asignadas")));
        model.addAttribute("ultimasDonaciones", donaciones.stream().limit(ULTIMAS).toList());
        model.addAttribute("enCamino", donaciones.stream().filter(d -> "transito".equals(d.estado())).findFirst().orElse(null));
        return "donante/inicio";
    }

    private static long contar(List<Donacion> donaciones, String estado) {
        return donaciones.stream().filter(d -> estado.equals(d.estado())).count();
    }

    public record Indicador(String icono, String tono, long valor, String etiqueta) {
    }

}

package com.donatrack.cliente.web.entidad;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.entidad.EntidadApi.DonacionAsignada;
import com.donatrack.cliente.web.entidad.EntidadApi.Necesidad;

/**
 * Inicio de la entidad beneficiaria: resumen de necesidades y donaciones asignadas, entregas en camino
 * (con seguimiento y confirmación de recepción) y accesos al resto de sus pantallas. Es el destino del login.
 */
@Controller
public class EntidadInicioController {

    /** Necesidades activas que se muestran en el inicio. */
    static final int MAX_NECESIDADES_INICIO = 10;

    private final EntidadApi api;

    public EntidadInicioController(EntidadApi api) {
        this.api = api;
    }

    @GetMapping("/entidad")
    public String inicio(Model model) {
        List<Necesidad> necesidades = api.necesidades(true);
        List<DonacionAsignada> donaciones = api.donaciones();
        long satisfechas = necesidades.stream().filter(n -> n.cubierta() >= n.solicitada()).count();
        List<DonacionAsignada> enCamino = donaciones.stream().filter(d -> "transito".equals(d.estado())).toList();

        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad("inicio"));
        model.addAttribute("indicadores", List.of(
                new Indicador("clock", "warning", necesidades.size() - satisfechas, "Necesidades activas"),
                new Indicador("check-circle", "success", satisfechas, "Necesidades satisfechas"),
                new Indicador("package", "info", donaciones.size(), "Donaciones asignadas"),
                new Indicador("truck", "orange", enCamino.size(), "En camino")));
        List<Necesidad> activas = necesidades.stream().filter(n -> n.cubierta() < n.solicitada()).toList();
        // Solo las primeras 10: el resto, en «Gestionar necesidades».
        model.addAttribute("necesidadesActivas", activas.stream().limit(MAX_NECESIDADES_INICIO).toList());
        model.addAttribute("totalNecesidadesActivas", activas.size());
        model.addAttribute("entregasEnCamino", enCamino);
        model.addAttribute("sinPaso", api.sinPasoDelCamion(enCamino));
        return "entidad/inicio";
    }

    public record Indicador(String icono, String tono, long valor, String etiqueta) {
    }

}

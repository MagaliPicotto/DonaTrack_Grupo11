package com.donatrack.cliente.web.entidad;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.web.NavegacionAreas;
import com.donatrack.cliente.web.entidad.EntidadController.DonacionEntidadMock;
import com.donatrack.cliente.web.entidad.EntidadController.NecesidadMock;

import jakarta.servlet.http.HttpSession;

/**
 * Inicio de la entidad beneficiaria: resumen de necesidades y donaciones asignadas, entregas en camino
 * (con seguimiento y confirmación de recepción) y accesos al resto de sus pantallas. Es el destino del login.
 */
@Controller
public class EntidadInicioController {

    @GetMapping("/entidad")
    public String inicio(Model model, HttpSession sesion) {
        List<NecesidadMock> necesidades = NecesidadesDemo.de(sesion).vigentes();
        List<DonacionEntidadMock> donaciones = EntidadController.DONACIONES;
        long satisfechas = necesidades.stream().filter(n -> n.cubierta() >= n.solicitada()).count();
        List<DonacionEntidadMock> enCamino = donaciones.stream().filter(d -> "transito".equals(d.estado())).toList();

        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad("inicio"));
        model.addAttribute("indicadores", List.of(
                new Indicador("clock", "warning", necesidades.size() - satisfechas, "Necesidades activas"),
                new Indicador("check-circle", "success", satisfechas, "Necesidades satisfechas"),
                new Indicador("package", "info", donaciones.size(), "Donaciones asignadas"),
                new Indicador("truck", "orange", enCamino.size(), "En camino")));
        model.addAttribute("necesidadesActivas", necesidades.stream().filter(n -> n.cubierta() < n.solicitada()).toList());
        model.addAttribute("entregasEnCamino", enCamino);
        return "entidad/inicio";
    }

    public record Indicador(String icono, String tono, long valor, String etiqueta) {
    }

}

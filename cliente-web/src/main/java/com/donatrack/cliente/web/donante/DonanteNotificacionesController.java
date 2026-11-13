package com.donatrack.cliente.web.donante;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.Notificacion;
import com.donatrack.cliente.web.NavegacionAreas;

/** Notificaciones del donante (boceto 15, R8): traslados, entregas, misiones e insignias. Datos de muestra. */
@Controller
public class DonanteNotificacionesController {

    @GetMapping("/donante/notificaciones")
    public String notificaciones(Model model) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante(null));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Notificaciones", "/donante/notificaciones", true)));
        model.addAttribute("notificaciones", List.of(
                new Notificacion("truck", "Tu donación DT-2026-033 está en traslado",
                        "El camión AB 123 CD salió hacia Hogar San José.", "Hace 2 h", true, "/donante/seguimiento/DT-2026-033"),
                new Notificacion("check-circle", "Tu donación DT-2026-021 fue entregada",
                        "Comedor Manos Abiertas confirmó la recepción y subió una foto.", "Ayer", false, "/donante/donaciones/DT-2026-021"),
                new Notificacion("package", "Asignamos tu donación DT-2026-038",
                        "Los abrigos de invierno van a Comedor Los Pinos.", "Hace 3 días", false, "/donante/donaciones/DT-2026-038"),
                new Notificacion("heart", "Ganaste la insignia «Red solidaria»",
                        "Ayudaste a más de una entidad. ¡Gracias!", "Hace 5 días", false, "/donante/incentivos")));
        return "donante/notificaciones";
    }

}

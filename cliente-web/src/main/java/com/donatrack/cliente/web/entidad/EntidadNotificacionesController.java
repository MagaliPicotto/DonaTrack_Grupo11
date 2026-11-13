package com.donatrack.cliente.web.entidad;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.Notificacion;
import com.donatrack.cliente.web.NavegacionAreas;

/** Notificaciones de la entidad (boceto 33, R13): donaciones en camino, recordatorios y necesidades cubiertas. */
@Controller
public class EntidadNotificacionesController {

    @GetMapping("/entidad/notificaciones")
    public String notificaciones(Model model) {
        model.addAttribute("navEnlaces", NavegacionAreas.pestanasEntidad(null));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/entidad", false),
                new EnlaceNav("Notificaciones", "/entidad/notificaciones", true)));
        model.addAttribute("notificaciones", List.of(
                new Notificacion("truck", "La donación DT-2026-033 está en camino",
                        "El camión AB 123 CD llega hoy entre las 14 y las 16 h.", "Hace 1 h", true, "/entidad/seguimiento/DT-2026-033"),
                new Notificacion("clock", "Confirmá la recepción de DT-2026-033",
                        "Cuando llegue, subí una foto de los bienes recibidos.", "Hace 1 h", false, "/entidad/donaciones/DT-2026-033/recepcion"),
                new Notificacion("package", "Te asignaron la donación DT-2026-040",
                        "10 cajas de alimentos secos para la despensa.", "Ayer", false, "/entidad/donaciones/DT-2026-040"),
                new Notificacion("check-circle", "Necesidad cubierta: Ropa de cama",
                        "Recibiste las 12 unidades que pediste.", "Hace 4 días", false, "/entidad/necesidades")));
        return "entidad/notificaciones";
    }

}

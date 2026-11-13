package com.donatrack.cliente.web.admin;

import static com.donatrack.cliente.web.admin.AdminDonacionesController.noEncontrado;
import static com.donatrack.cliente.web.admin.AdminDonacionesController.tieneValor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.admin.AdminDatos.Donacion;

/**
 * Asignación de donaciones en depósito (bocetos 41 y 42, R17): muestra los dos rankings,
 * las entidades presentes en ambos y la propuesta; también permite elegir la entidad a mano.
 */
@Controller
public class AdminAsignacionController {

    @GetMapping("/admin/asignacion")
    public String asignacion(@RequestParam(required = false) String donacion, Model model) {
        AdminVista.preparar(model, AdminVista.ASIGNACION);
        model.addAttribute("opcionesPendientes", AdminDatos.pendientesDeAsignar().stream()
                .map(d -> new Opcion(d.codigo(), d.codigo() + " · " + d.descripcion())).toList());
        model.addAttribute("opcionesEntidad", AdminDatos.opcionesEntidad());
        if (tieneValor(donacion)) {
            Donacion elegida = AdminDatos.donacion(donacion)
                    .filter(Donacion::pendienteDeAsignar)
                    .orElseThrow(() -> noEncontrado("La donación no está pendiente de asignación."));
            model.addAttribute("donacionElegida", elegida);
            model.addAttribute("recomendacion", AdminDatos.recomendacion(elegida.codigo()));
        }
        return "admin/asignacion";
    }

    @PostMapping("/admin/asignacion")
    public String confirmar(@RequestParam String donacion,
                            @RequestParam(required = false) String entidad,
                            RedirectAttributes redirect) {
        Donacion elegida = AdminDatos.donacion(donacion).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        if (!tieneValor(entidad)) {
            AdminVista.avisar(redirect, "danger", "No se confirmó la asignación.", "Elegí la entidad destino.");
            return "redirect:/admin/asignacion?donacion=" + elegida.codigo();
        }
        String nombreEntidad = AdminDatos.opcionesEntidad().stream()
                .filter(o -> o.valor().equals(entidad) || o.etiqueta().equals(entidad))
                .map(Opcion::etiqueta).findFirst().orElse(entidad);
        AdminVista.avisar(redirect, "success", "Asignación confirmada.",
                elegida.codigo() + " pasó de En depósito a Asignada para " + nombreEntidad
                        + ". Se notificó al donante y a la entidad.");
        return "redirect:/admin/asignacion";
    }

}

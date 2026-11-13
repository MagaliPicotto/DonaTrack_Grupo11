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
 * Asignación de donaciones en depósito (bocetos 41 y 42, R17): el servicio de asignaciones propone las necesidades
 * abiertas compatibles y la persona administradora confirma una.
 */
@Controller
public class AdminAsignacionController {

    private final AdminApi api;

    public AdminAsignacionController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin/asignacion")
    public String asignacion(@RequestParam(required = false) String donacion, Model model) {
        AdminVista.preparar(model, AdminVista.ASIGNACION);
        model.addAttribute("opcionesPendientes", api.pendientesDeAsignar().stream()
                .map(d -> new Opcion(d.id(), d.codigo() + " · " + d.descripcion())).toList());
        if (tieneValor(donacion)) {
            Donacion elegida = api.donacion(donacion)
                    .filter(Donacion::pendienteDeAsignar)
                    .orElseThrow(() -> noEncontrado("La donación no está pendiente de asignación."));
            model.addAttribute("donacionElegida", elegida);
            model.addAttribute("recomendacion", api.recomendacion(elegida.id()));
        }
        return "admin/asignacion";
    }

    @PostMapping("/admin/asignacion")
    public String confirmar(@RequestParam String donacion,
                            @RequestParam(required = false) String necesidad,
                            RedirectAttributes redirect) {
        Donacion elegida = api.donacion(donacion).orElseThrow(() -> noEncontrado("No se encontró la donación."));
        if (!tieneValor(necesidad)) {
            AdminVista.avisar(redirect, "danger", "No se confirmó la asignación.", "Elegí la necesidad destino.");
            return "redirect:/admin/asignacion?donacion=" + elegida.id();
        }
        api.asignar(elegida.id(), necesidad);
        AdminVista.avisar(redirect, "success", "Asignación confirmada.",
                elegida.codigo() + " pasó de En depósito a Asignada. Se notificó al donante y a la entidad.");
        return "redirect:/admin/asignacion";
    }
}

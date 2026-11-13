package com.donatrack.cliente.web.admin;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.web.admin.AdminDatos.MesCantidad;

/** Panel de administración: KPIs, accesos directos y evolución general (bocetos 34 y 35). */
@Controller
public class AdminPanelController {

    private final AdminApi api;

    public AdminPanelController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin")
    public String panel(Model model) {
        AdminVista.preparar(model, AdminVista.PANEL);

        List<MesCantidad> donadas = api.donacionesPorMes();
        List<MesCantidad> entregadas = api.entregadasPorMes();
        int totalDonadas = donadas.stream().mapToInt(MesCantidad::cantidad).sum();
        int totalEntregadas = entregadas.stream().mapToInt(MesCantidad::cantidad).sum();
        int maximo = Math.max(1, donadas.stream().mapToInt(MesCantidad::cantidad).max().orElse(1));

        model.addAttribute("kpiDonacionesMes", donadas.get(donadas.size() - 1).cantidad());
        model.addAttribute("pendientes", api.pendientesDeAsignar());
        model.addAttribute("fallidas", api.entregasFallidas());
        model.addAttribute("kpiEntidades", api.cantidadEntidades());
        List<AdminDatos.Camion> camiones = api.camiones();
        model.addAttribute("kpiCamionesDisponibles", camiones.stream().filter(AdminDatos.Camion::disponible).count());
        model.addAttribute("kpiCamionesTotal", camiones.size());

        model.addAttribute("donadasPorMes", donadas);
        model.addAttribute("entregadasPorMes", entregadas);
        model.addAttribute("maximoMensual", maximo);
        model.addAttribute("totalDonadas", totalDonadas);
        model.addAttribute("totalEntregadas", totalEntregadas);
        model.addAttribute("tasaEntrega", totalDonadas == 0 ? 0 : Math.round(totalEntregadas * 100.0 / totalDonadas));
        return "admin/panel";
    }

}

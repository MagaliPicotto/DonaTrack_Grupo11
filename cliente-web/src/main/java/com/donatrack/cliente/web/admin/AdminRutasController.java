package com.donatrack.cliente.web.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;


/** Rutas del día (boceto 53): camión, chofer, salida, paradas y estado. Solo consulta: el admin no entra al panel del chofer. */
@Controller
public class AdminRutasController {

    private final AdminApi api;

    public AdminRutasController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin/rutas")
    public String rutas(Model model) {
        AdminVista.preparar(model, AdminVista.CAMIONES);
        model.addAttribute("rutas", api.rutasDelDia());
        return "admin/rutas";
    }

}

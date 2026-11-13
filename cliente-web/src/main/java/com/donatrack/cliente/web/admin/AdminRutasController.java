package com.donatrack.cliente.web.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.donatrack.cliente.web.chofer.RutasDemo;

/** Rutas del día (boceto 53): camión, chofer, salida, paradas y estado. Solo consulta: el admin no entra al panel del chofer. */
@Controller
public class AdminRutasController {

    @GetMapping("/admin/rutas")
    public String rutas(Model model) {
        AdminVista.preparar(model, AdminVista.CAMIONES);
        model.addAttribute("rutas", RutasDemo.rutasDelDia());
        return "admin/rutas";
    }

}

package com.donatrack.cliente.web.admin;

import java.time.DateTimeException;
import java.time.YearMonth;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Ranking mensual de donantes (top 3 destacado) e historial por período (bocetos 54 y 55, R19). */
@Controller
public class AdminRankingController {

    private final AdminApi api;

    public AdminRankingController(AdminApi api) {
        this.api = api;
    }

    @GetMapping("/admin/ranking")
    public String ranking(Model model) {
        AdminVista.preparar(model, AdminVista.RANKING);
        // Incentivos guarda el ranking al cerrar el mes (día 1): el último disponible es el del mes anterior.
        YearMonth ultimoCerrado = YearMonth.now().minusMonths(1);
        model.addAttribute("periodo", AdminDatos.nombrePeriodo(ultimoCerrado));
        model.addAttribute("posiciones", api.ranking(ultimoCerrado));
        return "admin/ranking/actual";
    }

    @GetMapping("/admin/ranking/historial")
    public String historial(@RequestParam(required = false) Integer mes,
                            @RequestParam(required = false) Integer anio,
                            Model model) {
        AdminVista.preparar(model, AdminVista.RANKING);
        YearMonth periodo = YearMonth.now().minusMonths(1);
        if (mes != null && anio != null) {
            try {
                periodo = YearMonth.of(anio, mes);
            } catch (DateTimeException e) {
                AdminVista.avisar(model, "warning", "Período inválido.", "Mostramos el mes anterior.");
            }
        }
        model.addAttribute("mesElegido", String.valueOf(periodo.getMonthValue()));
        model.addAttribute("anioElegido", String.valueOf(periodo.getYear()));
        model.addAttribute("periodo", AdminDatos.nombrePeriodo(periodo));
        model.addAttribute("posiciones", api.ranking(periodo));
        model.addAttribute("opcionesMes", AdminDatos.opcionesMes());
        model.addAttribute("opcionesAnio", AdminDatos.opcionesAnio());
        return "admin/ranking/historial";
    }

}

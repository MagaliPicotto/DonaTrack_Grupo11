package com.donatrack.cliente.web.admin;

import java.time.DateTimeException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.donatrack.cliente.ui.Ui.Opcion;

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
        // Solo se ofrecen los meses que tienen ranking generado: el más nuevo, si no se eligió uno de esos.
        List<YearMonth> periodos = api.periodosConRanking();
        YearMonth periodo = periodos.isEmpty() ? YearMonth.now().minusMonths(1) : periodos.get(0);
        if (mes != null && anio != null) {
            try {
                YearMonth pedido = YearMonth.of(anio, mes);
                if (periodos.contains(pedido)) {
                    periodo = pedido;
                } else {
                    AdminVista.avisar(model, "warning", "No hay ranking de ese mes.", "Mostramos el más reciente.");
                }
            } catch (DateTimeException e) {
                AdminVista.avisar(model, "warning", "Período inválido.", "Mostramos el más reciente.");
            }
        }
        YearMonth elegido = periodo;
        List<Opcion> meses = AdminDatos.opcionesMes();
        model.addAttribute("hayRankings", !periodos.isEmpty());
        model.addAttribute("mesElegido", String.valueOf(elegido.getMonthValue()));
        model.addAttribute("anioElegido", String.valueOf(elegido.getYear()));
        model.addAttribute("periodo", AdminDatos.nombrePeriodo(elegido));
        model.addAttribute("posiciones", periodos.isEmpty() ? List.of() : api.ranking(elegido));
        model.addAttribute("opcionesAnio", periodos.stream().map(p -> String.valueOf(p.getYear())).distinct()
                .map(a -> new Opcion(a, a)).toList());
        model.addAttribute("opcionesMes", meses.stream()
                .filter(o -> periodos.contains(YearMonth.of(elegido.getYear(), Integer.parseInt(o.valor())))).toList());
        // Año -> meses con ranking, para que el script cambie los meses al elegir otro año.
        Map<String, List<Opcion>> mesesPorAnio = new LinkedHashMap<>();
        periodos.forEach(p -> mesesPorAnio.computeIfAbsent(String.valueOf(p.getYear()), a -> new ArrayList<>()));
        mesesPorAnio.forEach((a, lista) -> lista.addAll(meses.stream()
                .filter(o -> periodos.contains(YearMonth.of(Integer.parseInt(a), Integer.parseInt(o.valor())))).toList()));
        model.addAttribute("mesesPorAnio", mesesPorAnio);
        return "admin/ranking/historial";
    }

}

package com.donatrack.cliente.web.donante;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.ui.Ui.ItemTab;
import com.donatrack.cliente.ui.Ui.Opcion;
import com.donatrack.cliente.web.NavegacionAreas;

/**
 * Mi impacto (bocetos 16 y 17): kilos, donaciones y entidades ayudadas, con gráfico por mes o por semana
 * y comparación entre dos semanas. Datos de muestra (en la API: estadísticas y evolución de incentivos).
 */
@Controller
public class DonanteImpactoController {

    private static final List<Periodo> MESES = List.of(
            new Periodo("jun", "Junio", 24, 1), new Periodo("jul", "Julio", 40, 2), new Periodo("ago", "Agosto", 36, 2),
            new Periodo("sep", "Septiembre", 52, 3), new Periodo("oct", "Octubre", 68, 3), new Periodo("nov", "Noviembre", 51, 3));

    private static final Map<String, Periodo> SEMANAS = new LinkedHashMap<>();

    static {
        for (Periodo p : List.of(
                new Periodo("S39", "S39 · 21-27 sep", 14, 1), new Periodo("S40", "S40 · 28 sep-4 oct", 31, 2),
                new Periodo("S41", "S41 · 5-11 oct", 22, 1), new Periodo("S42", "S42 · 12-18 oct", 80, 2),
                new Periodo("S43", "S43 · 19-25 oct", 49, 2), new Periodo("S44", "S44 · 26 oct-1 nov", 26, 1),
                new Periodo("S45", "S45 · 2-8 nov", 61, 2), new Periodo("S46", "S46 · 9-15 nov", 28, 1))) {
            SEMANAS.put(p.clave(), p);
        }
    }

    @GetMapping("/donante/impacto")
    public String impacto(@RequestParam(defaultValue = "mes") String vista,
                          @RequestParam(defaultValue = "S42") String base,
                          @RequestParam(defaultValue = "S46") String comparar,
                          Model model) {
        boolean porSemana = "semana".equals(vista);
        List<Periodo> periodos = porSemana ? List.copyOf(SEMANAS.values()) : MESES;

        model.addAttribute("navEnlaces", NavegacionAreas.pestanasDonante("impacto"));
        model.addAttribute("migas", List.of(
                new EnlaceNav("Inicio", "/donante", false),
                new EnlaceNav("Mi impacto", "/donante/impacto", true)));
        model.addAttribute("vistas", List.of(
                new ItemTab("mes", "Por mes", null, "/donante/impacto?vista=mes"),
                new ItemTab("semana", "Por semana", null, "/donante/impacto?vista=semana")));
        model.addAttribute("vista", porSemana ? "semana" : "mes");
        model.addAttribute("kilosTotales", MESES.stream().mapToInt(Periodo::kilos).sum());
        model.addAttribute("donacionesTotales", MESES.stream().mapToInt(Periodo::donaciones).sum());
        model.addAttribute("entidadesAyudadas", 4);
        model.addAttribute("periodos", periodos);
        model.addAttribute("maximoKilos", periodos.stream().mapToInt(Periodo::kilos).max().orElse(1));

        if (porSemana) {
            Periodo semanaBase = SEMANAS.getOrDefault(base, SEMANAS.get("S42"));
            Periodo semanaComparada = SEMANAS.getOrDefault(comparar, SEMANAS.get("S46"));
            model.addAttribute("opcionesSemana", SEMANAS.values().stream().map(p -> new Opcion(p.clave(), p.nombre())).toList());
            model.addAttribute("semanaBase", semanaBase);
            model.addAttribute("semanaComparada", semanaComparada);
            model.addAttribute("variacionKilos", Variacion.entre(semanaBase.kilos(), semanaComparada.kilos(), "kg"));
            model.addAttribute("variacionDonaciones", Variacion.entre(semanaBase.donaciones(), semanaComparada.donaciones(), "don."));
        }
        return "donante/impacto";
    }

    public record Periodo(String clave, String nombre, int kilos, int donaciones) {
    }

    /** Diferencia entre dos períodos, con texto listo para mostrar (por ejemplo «−52 kg (−65%)»). */
    public record Variacion(int desde, int hasta, String texto, boolean subio) {

        static Variacion entre(int desde, int hasta, String unidad) {
            int diferencia = hasta - desde;
            long porcentaje = desde == 0 ? 0 : Math.round(diferencia * 100.0 / desde);
            String signo = diferencia > 0 ? "+" : (diferencia < 0 ? "−" : "");
            String texto = signo + Math.abs(diferencia) + " " + unidad + " (" + signo + Math.abs(porcentaje) + "%)";
            return new Variacion(desde, hasta, texto, diferencia >= 0);
        }
    }

}
